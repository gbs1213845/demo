package com.chargingstation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chargingstation.common.PageRequest;
import com.chargingstation.common.Result;
import com.chargingstation.entity.*;
import com.chargingstation.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 预约记录控制器
 */
@RestController
@RequestMapping("/reservation")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;
    
    @Autowired
    private ChargingRecordService chargingRecordService;
    
    @Autowired
    private ChargingStationService chargingStationService;
    
    @Autowired
    private BillService billService;

    /**
     * 分页查询预约记录
     */
    @PostMapping("/query_page")
    public Result<Map<String, Object>> queryPage(@RequestBody PageRequest pageRequest) {
        Page<Reservation> page = new Page<>(pageRequest.getCurrent(), pageRequest.getSize());
        QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
        
        // 普通用户只能查询自己的记录，管理员可以查询所有记录
        if (pageRequest.getUserType() != null && pageRequest.getUserType() == 1 && pageRequest.getUserId() != null) {
            wrapper.eq("user_id", pageRequest.getUserId());
        }
        
        // 根据查询类型排序
        if ("recent".equals(pageRequest.getQueryType())) {
            // 最近使用：按开始时间倒序
            wrapper.orderByDesc("start_time");
        } else if ("most".equals(pageRequest.getQueryType())) {
            // 最常使用：需要先查询所有记录，然后按充电桩ID分组统计
            wrapper.orderByDesc("start_time");
        } else {
            // 默认按创建时间倒序
            wrapper.orderByDesc("create_time");
        }
        
        Page<Reservation> result = reservationService.page(page, wrapper);
        
        // 如果是"最常使用"查询，需要按充电桩ID分组统计使用次数
        List<Reservation> records = result.getRecords();
        if ("most".equals(pageRequest.getQueryType()) && pageRequest.getUserId() != null) {
            // 先查询所有记录进行统计
            QueryWrapper<Reservation> countWrapper = new QueryWrapper<>();
            countWrapper.eq("user_id", pageRequest.getUserId());
            List<Reservation> allRecords = reservationService.list(countWrapper);
            
            // 统计每个充电桩的使用次数
            Map<Integer, Long> stationUsageCount = allRecords.stream()
                .filter(r -> r.getStationId() != null)
                .collect(Collectors.groupingBy(Reservation::getStationId, Collectors.counting()));
            
            // 按使用次数降序排序
            records = records.stream()
                .sorted((r1, r2) -> {
                    Long count1 = stationUsageCount.getOrDefault(r1.getStationId(), 0L);
                    Long count2 = stationUsageCount.getOrDefault(r2.getStationId(), 0L);
                    int compare = count2.compareTo(count1);
                    if (compare != 0) {
                        return compare;
                    }
                    // 如果次数相同，按时间倒序
                    if (r1.getStartTime() != null && r2.getStartTime() != null) {
                        return r2.getStartTime().compareTo(r1.getStartTime());
                    }
                    return 0;
                })
                .collect(Collectors.toList());
        }
        
        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 根据ID删除预约记录
     */
    @PostMapping("/delete_by_id")
    public Result<Void> deleteById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        reservationService.removeById(id);
        return Result.success("删除成功", null);
    }

    /**
     * 保存预约记录
     * 当状态变为"充电中"时，自动创建充电记录
     * 当状态从"充电中"变为"已完成"时，自动结束充电记录并创建账单
     */
    @PostMapping("/save")
    @Transactional
    public Result<Void> save(@RequestBody Reservation reservation) {
        // 验证必要字段
        if (reservation.getUserId() == null) {
            return Result.error("用户ID不能为空");
        }
        if (reservation.getStationId() == null) {
            return Result.error("充电桩ID不能为空");
        }
        
        Integer oldStatus = null;
        
        // 如果是更新操作，获取旧状态
        if (reservation.getId() != null) {
            Reservation oldReservation = reservationService.getById(reservation.getId());
            if (oldReservation != null) {
                oldStatus = oldReservation.getStatus();
            }
        }
        
        // 设置创建时间和更新时间
        if (reservation.getId() == null) {
            reservation.setCreateTime(LocalDateTime.now());
        }
        reservation.setUpdateTime(LocalDateTime.now());
        
        // 保存预约记录
        reservationService.saveOrUpdate(reservation);
        
        // 重新查询以确保获取到最新的ID（如果是新增）
        if (reservation.getId() == null) {
            // 如果ID仍然为null，说明保存失败
            return Result.error("保存预约记录失败");
        }
        
        Integer newStatus = reservation.getStatus();
        
        // 状态从其他状态变为"充电中"(2)时，创建充电记录
        // 包括新增预约时直接设置为"充电中"的情况（oldStatus为null）
        // 需要确保预约记录已保存且有ID，且stationId不为空
        if (newStatus != null && newStatus == 2 && (oldStatus == null || oldStatus != 2)) {
            // 确保预约记录有ID（保存后应该已经有ID）
            if (reservation.getId() != null && reservation.getStationId() != null) {
                try {
                    createChargingRecord(reservation);
                } catch (RuntimeException e) {
                    // 如果创建充电记录失败，回滚事务
                    throw e;
                }
            }
        }
        
        // 状态从"充电中"(2)变为"已完成"(3)时，结束充电记录并创建账单
        if (oldStatus != null && oldStatus == 2 && newStatus != null && newStatus == 3) {
            if (reservation.getId() != null && reservation.getStationId() != null) {
                try {
                    completeChargingRecord(reservation);
                } catch (RuntimeException e) {
                    // 如果完成充电记录失败，回滚事务
                    throw e;
                }
            }
        }
        
        return Result.success("保存成功", null);
    }
    
    /**
     * 创建充电记录（当预约状态变为"充电中"时）
     */
    private void createChargingRecord(Reservation reservation) {
        // 验证必要字段
        if (reservation.getStationId() == null) {
            throw new RuntimeException("充电桩ID不能为空");
        }
        if (reservation.getUserId() == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        
        // 查询充电桩信息获取单价
        ChargingStation station = chargingStationService.getById(reservation.getStationId());
        if (station == null || station.getPrice() == null) {
            throw new RuntimeException("充电桩不存在或价格未设置");
        }
        
        // 检查是否已经存在充电记录
        QueryWrapper<ChargingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("reservation_id", reservation.getId());
        wrapper.eq("status", 1); // 充电中
        ChargingRecord existingRecord = chargingRecordService.getOne(wrapper);
        
        if (existingRecord != null) {
            // 如果已存在充电中的记录，不重复创建
            return;
        }
        
        // 创建充电记录
        ChargingRecord record = new ChargingRecord();
        record.setUserId(reservation.getUserId());
        record.setStationId(reservation.getStationId());
        record.setReservationId(reservation.getId());
        record.setStartTime(reservation.getStartTime() != null ? reservation.getStartTime() : LocalDateTime.now());
        record.setStatus(1); // 充电中
        record.setPrice(station.getPrice());
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        chargingRecordService.save(record);
    }
    
    /**
     * 完成充电记录并创建账单（当预约状态从"充电中"变为"已完成"时）
     */
    private void completeChargingRecord(Reservation reservation) {
        // 查找该预约对应的充电记录
        QueryWrapper<ChargingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("reservation_id", reservation.getId());
        wrapper.orderByDesc("create_time");
        wrapper.last("LIMIT 1");
        ChargingRecord record = chargingRecordService.getOne(wrapper);
        
        if (record == null) {
            // 如果没有找到充电记录，创建一个
            createChargingRecord(reservation);
            record = chargingRecordService.getOne(wrapper);
        }
        
        if (record == null) {
            throw new RuntimeException("无法找到或创建充电记录");
        }
        
        // 如果充电记录已经是已完成状态，不重复处理
        if (record.getStatus() != null && record.getStatus() == 2) {
            // 检查是否已有账单
            QueryWrapper<Bill> billWrapper = new QueryWrapper<>();
            billWrapper.eq("record_id", record.getId());
            Bill existingBill = billService.getOne(billWrapper);
            if (existingBill != null) {
                return; // 已有账单，不重复创建
            }
        }
        
        // 计算充电时长和充电量（模拟数据）
        LocalDateTime endTime = reservation.getEndTime() != null ? reservation.getEndTime() : LocalDateTime.now();
        long minutes = java.time.Duration.between(record.getStartTime(), endTime).toMinutes();
        int duration = (int) Math.max(1, minutes); // 至少1分钟
        
        // 模拟充电量：根据时长和功率计算（假设功率为7kW，慢充）
        BigDecimal power = BigDecimal.valueOf(7.0); // 默认7kW
        ChargingStation station = chargingStationService.getById(reservation.getStationId());
        if (station != null && station.getPower() != null) {
            power = station.getPower();
        }
        BigDecimal chargingAmount = power.multiply(BigDecimal.valueOf(duration)).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        
        // 更新充电记录
        record.setEndTime(endTime);
        record.setDuration(duration);
        record.setChargingAmount(chargingAmount);
        record.setTotalCost(chargingAmount.multiply(record.getPrice()));
        record.setStatus(2); // 已完成
        record.setUpdateTime(LocalDateTime.now());
        chargingRecordService.updateById(record);
        
        // 检查是否已有账单
        QueryWrapper<Bill> billWrapper = new QueryWrapper<>();
        billWrapper.eq("record_id", record.getId());
        Bill existingBill = billService.getOne(billWrapper);
        
        if (existingBill == null) {
            // 创建账单
            Bill bill = new Bill();
            bill.setUserId(reservation.getUserId());
            bill.setRecordId(record.getId());
            bill.setBillNo("BILL" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8));
            bill.setAmount(record.getTotalCost());
            bill.setPayStatus(1); // 未支付
            bill.setCreateTime(LocalDateTime.now());
            bill.setUpdateTime(LocalDateTime.now());
            billService.save(bill);
        }
    }

    /**
     * 根据ID查询预约记录
     */
    @PostMapping("/select_by_id")
    public Result<Reservation> selectById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        Reservation reservation = reservationService.getById(id);
        return Result.success(reservation);
    }

    /**
     * 根据用户ID查询预约记录
     */
    @PostMapping("/query_by_user")
    public Result<Map<String, Object>> queryByUser(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer current = (Integer) params.getOrDefault("current", 1);
        Integer size = (Integer) params.getOrDefault("size", 10);
        Page<Reservation> page = new Page<>(current, size);
        QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        Page<Reservation> result = reservationService.page(page, wrapper);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 查询最近使用的充电桩（按时间倒序，取最近的N条）
     */
    @PostMapping("/query_recent")
    public Result<Map<String, Object>> queryRecent(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer limit = (Integer) params.getOrDefault("limit", 10);
        
        QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
        if (userId != null) {
            wrapper.eq("user_id", userId);
        }
        wrapper.orderByDesc("start_time");
        wrapper.last("LIMIT " + limit);
        
        List<Reservation> records = reservationService.list(wrapper);
        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", records.size());
        return Result.success(data);
    }

    /**
     * 查询最常使用的充电桩（按使用次数统计）
     */
    @PostMapping("/query_most_used")
    public Result<Map<String, Object>> queryMostUsed(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer limit = (Integer) params.getOrDefault("limit", 10);
        
        QueryWrapper<Reservation> wrapper = new QueryWrapper<>();
        if (userId != null) {
            wrapper.eq("user_id", userId);
        }
        wrapper.select("station_id", "COUNT(*) as usage_count");
        wrapper.groupBy("station_id");
        wrapper.orderByDesc("usage_count");
        wrapper.last("LIMIT " + limit);
        
        List<Map<String, Object>> stationUsage = reservationService.listMaps(wrapper);
        
        // 获取每个充电桩的最近使用记录
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (Map<String, Object> usage : stationUsage) {
            Integer stationId = (Integer) usage.get("station_id");
            QueryWrapper<Reservation> recordWrapper = new QueryWrapper<>();
            if (userId != null) {
                recordWrapper.eq("user_id", userId);
            }
            recordWrapper.eq("station_id", stationId);
            recordWrapper.orderByDesc("start_time");
            recordWrapper.last("LIMIT 1");
            Reservation latestRecord = reservationService.getOne(recordWrapper);
            
            Map<String, Object> item = new HashMap<>();
            item.put("stationId", stationId);
            item.put("usageCount", usage.get("usage_count"));
            item.put("latestRecord", latestRecord);
            result.add(item);
        }
        
        Map<String, Object> data = new HashMap<>();
        data.put("records", result);
        data.put("total", result.size());
        return Result.success(data);
    }
}

