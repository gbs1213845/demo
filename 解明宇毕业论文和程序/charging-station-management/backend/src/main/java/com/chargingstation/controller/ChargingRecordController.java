package com.chargingstation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chargingstation.common.PageRequest;
import com.chargingstation.common.Result;
import com.chargingstation.entity.ChargingRecord;
import com.chargingstation.service.ChargingRecordService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 充电记录控制器
 */
@RestController
@RequestMapping("/chargingRecord")
public class ChargingRecordController {

    @Autowired
    private ChargingRecordService chargingRecordService;

    /**
     * 分页查询充电记录
     */
    @PostMapping("/query_page")
    public Result<Map<String, Object>> queryPage(@RequestBody PageRequest pageRequest) {
        Page<ChargingRecord> page = new Page<>(pageRequest.getCurrent(), pageRequest.getSize());
        QueryWrapper<ChargingRecord> wrapper = new QueryWrapper<>();
        
        // 普通用户（userType == 1）只能查询自己的记录，管理员（userType == 2 或不传递userType）可以查询所有记录
        // 只有当userType明确为1且userId不为null时，才添加用户ID过滤条件
        if (pageRequest.getUserType() != null && pageRequest.getUserType() == 1 && pageRequest.getUserId() != null) {
            wrapper.eq("user_id", pageRequest.getUserId());
        }
        // 管理员查询时：不传递userType或userType != 1，不添加过滤条件，返回所有用户的数据
        
        // 根据查询类型排序
        if ("recent".equals(pageRequest.getQueryType())) {
            // 最近使用：按开始时间倒序
            wrapper.orderByDesc("start_time");
        } else if ("most".equals(pageRequest.getQueryType())) {
            // 最常使用：需要先查询所有记录，然后按充电桩ID分组统计
            // 这里先按时间倒序，前端或服务层可以进一步处理
            wrapper.orderByDesc("start_time");
        } else {
            // 默认按创建时间倒序
            wrapper.orderByDesc("create_time");
        }
        
        Page<ChargingRecord> result = chargingRecordService.page(page, wrapper);
        
        // 如果是"最常使用"查询，需要按充电桩ID分组统计使用次数
        List<ChargingRecord> records = result.getRecords();
        if ("most".equals(pageRequest.getQueryType()) && pageRequest.getUserId() != null) {
            // 先查询所有记录进行统计
            QueryWrapper<ChargingRecord> countWrapper = new QueryWrapper<>();
            countWrapper.eq("user_id", pageRequest.getUserId());
            List<ChargingRecord> allRecords = chargingRecordService.list(countWrapper);
            
            // 统计每个充电桩的使用次数
            Map<Integer, Long> stationUsageCount = allRecords.stream()
                .filter(r -> r.getStationId() != null)
                .collect(Collectors.groupingBy(ChargingRecord::getStationId, Collectors.counting()));
            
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
     * 根据ID删除充电记录
     */
    @PostMapping("/delete_by_id")
    public Result<Void> deleteById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        chargingRecordService.removeById(id);
        return Result.success("删除成功", null);
    }

    /**
     * 保存充电记录
     */
    @PostMapping("/save")
    public Result<Void> save(@RequestBody ChargingRecord chargingRecord) {
        if (chargingRecord.getId() == null) {
            chargingRecord.setCreateTime(LocalDateTime.now());
        }
        chargingRecord.setUpdateTime(LocalDateTime.now());
        chargingRecordService.saveOrUpdate(chargingRecord);
        return Result.success("保存成功", null);
    }

    /**
     * 根据ID查询充电记录
     */
    @PostMapping("/select_by_id")
    public Result<ChargingRecord> selectById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        ChargingRecord chargingRecord = chargingRecordService.getById(id);
        return Result.success(chargingRecord);
    }

    /**
     * 开始充电（模拟充电桩信号）
     */
    @PostMapping("/start_charging")
    public Result<ChargingRecord> startCharging(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer stationId = (Integer) params.get("stationId");
        Integer reservationId = (Integer) params.get("reservationId");
        BigDecimal price = new BigDecimal(params.get("price").toString());

        ChargingRecord record = new ChargingRecord();
        record.setUserId(userId);
        record.setStationId(stationId);
        record.setReservationId(reservationId);
        record.setStartTime(LocalDateTime.now());
        record.setStatus(1);
        record.setPrice(price);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        chargingRecordService.save(record);
        return Result.success(record);
    }

    /**
     * 结束充电（模拟充电桩信号）
     */
    @PostMapping("/end_charging")
    public Result<ChargingRecord> endCharging(@RequestBody Map<String, Object> params) {
        Integer recordId = (Integer) params.get("recordId");
        BigDecimal chargingAmount = new BigDecimal(params.get("chargingAmount").toString());

        ChargingRecord record = chargingRecordService.getById(recordId);
        if (record == null) {
            return Result.error("充电记录不存在");
        }

        // 如果传入了自定义时长，使用自定义时长，否则自动计算
        LocalDateTime endTime;
        int duration;
        if (params.containsKey("duration")) {
            duration = Integer.parseInt(params.get("duration").toString());
            endTime = record.getStartTime().plusMinutes(duration);
        } else {
            endTime = LocalDateTime.now();
            long minutes = java.time.Duration.between(record.getStartTime(), endTime).toMinutes();
            duration = (int) minutes;
        }
        
        record.setEndTime(endTime);
        record.setDuration(duration);
        record.setChargingAmount(chargingAmount);
        record.setTotalCost(chargingAmount.multiply(record.getPrice()));
        record.setStatus(2);
        record.setUpdateTime(LocalDateTime.now());
        chargingRecordService.updateById(record);
        return Result.success(record);
    }

    /**
     * 根据用户ID查询充电记录
     */
    @PostMapping("/query_by_user")
    public Result<Map<String, Object>> queryByUser(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer current = (Integer) params.getOrDefault("current", 1);
        Integer size = (Integer) params.getOrDefault("size", 10);
        Page<ChargingRecord> page = new Page<>(current, size);
        QueryWrapper<ChargingRecord> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        Page<ChargingRecord> result = chargingRecordService.page(page, wrapper);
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
        
        QueryWrapper<ChargingRecord> wrapper = new QueryWrapper<>();
        if (userId != null) {
            wrapper.eq("user_id", userId);
        }
        wrapper.orderByDesc("start_time");
        wrapper.last("LIMIT " + limit);
        
        List<ChargingRecord> records = chargingRecordService.list(wrapper);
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
        
        QueryWrapper<ChargingRecord> wrapper = new QueryWrapper<>();
        if (userId != null) {
            wrapper.eq("user_id", userId);
        }
        wrapper.select("station_id", "COUNT(*) as usage_count");
        wrapper.groupBy("station_id");
        wrapper.orderByDesc("usage_count");
        wrapper.last("LIMIT " + limit);
        
        List<Map<String, Object>> stationUsage = chargingRecordService.listMaps(wrapper);
        
        // 获取每个充电桩的最近使用记录
        List<Map<String, Object>> result = new java.util.ArrayList<>();
        for (Map<String, Object> usage : stationUsage) {
            Integer stationId = (Integer) usage.get("station_id");
            QueryWrapper<ChargingRecord> recordWrapper = new QueryWrapper<>();
            if (userId != null) {
                recordWrapper.eq("user_id", userId);
            }
            recordWrapper.eq("station_id", stationId);
            recordWrapper.orderByDesc("start_time");
            recordWrapper.last("LIMIT 1");
            ChargingRecord latestRecord = chargingRecordService.getOne(recordWrapper);
            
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

