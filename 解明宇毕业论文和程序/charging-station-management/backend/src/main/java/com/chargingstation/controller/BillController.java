package com.chargingstation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chargingstation.common.PageRequest;
import com.chargingstation.common.Result;
import com.chargingstation.entity.Bill;
import com.chargingstation.entity.ChargingRecord;
import com.chargingstation.entity.ChargingStation;
import com.chargingstation.entity.Coupon;
import com.chargingstation.entity.Reservation;
import com.chargingstation.entity.User;
import com.chargingstation.entity.UserCoupon;
import com.chargingstation.service.BillService;
import com.chargingstation.service.ChargingRecordService;
import com.chargingstation.service.ChargingStationService;
import com.chargingstation.service.CouponService;
import com.chargingstation.service.ReservationService;
import com.chargingstation.service.UserCouponService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 账单控制器
 */
@RestController
@RequestMapping("/bill")
public class BillController {

    @Autowired
    private BillService billService;

    @Autowired
    private ChargingStationService chargingStationService;

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private ChargingRecordService chargingRecordService;

    @Autowired
    private com.chargingstation.service.UserService userService;

    @Autowired
    private CouponService couponService;

    @Autowired
    private UserCouponService userCouponService;

    /**
     * 分页查询账单
     */
    @PostMapping("/query_page")
    public Result<Map<String, Object>> queryPage(@RequestBody PageRequest pageRequest) {
        Page<Bill> page = new Page<>(pageRequest.getCurrent(), pageRequest.getSize());
        QueryWrapper<Bill> wrapper = new QueryWrapper<>();
        
        // 普通用户（userType == 1）只能查询自己的记录，管理员（userType == 2 或不传递userType）可以查询所有记录
        // 只有当userType明确为1且userId不为null时，才添加用户ID过滤条件
        if (pageRequest.getUserType() != null && pageRequest.getUserType() == 1 && pageRequest.getUserId() != null) {
            wrapper.eq("user_id", pageRequest.getUserId());
        }
        // 管理员查询时：不传递userType或userType != 1，不添加过滤条件，返回所有用户的数据
        
        // 默认按创建时间倒序
        wrapper.orderByDesc("create_time");
        
        Page<Bill> result = billService.page(page, wrapper);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 根据ID删除账单
     */
    @PostMapping("/delete_by_id")
    public Result<Void> deleteById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        billService.removeById(id);
        return Result.success("删除成功", null);
    }

    /**
     * 保存账单
     */
    @PostMapping("/save")
    public Result<Void> save(@RequestBody Bill bill) {
        if (bill.getId() == null) {
            bill.setCreateTime(LocalDateTime.now());
        }
        bill.setUpdateTime(LocalDateTime.now());
        billService.saveOrUpdate(bill);
        return Result.success("保存成功", null);
    }

    /**
     * 根据ID查询账单
     */
    @PostMapping("/select_by_id")
    public Result<Bill> selectById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        Bill bill = billService.getById(id);
        return Result.success(bill);
    }

    /**
     * 创建账单
     */
    @PostMapping("/create")
    public Result<Bill> create(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer recordId = (Integer) params.get("recordId");
        Double amount = Double.parseDouble(params.get("amount").toString());

        Bill bill = new Bill();
        bill.setUserId(userId);
        bill.setRecordId(recordId);
        bill.setBillNo("BILL" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8));
        bill.setAmount(java.math.BigDecimal.valueOf(amount));
        bill.setPayStatus(1);
        bill.setCreateTime(LocalDateTime.now());
        bill.setUpdateTime(LocalDateTime.now());
        billService.save(bill);
        return Result.success(bill);
    }

    /**
     * 支付账单（从钱包扣款）- 旧接口，保留兼容性
     */
    @PostMapping("/pay")
    @org.springframework.transaction.annotation.Transactional
    public Result<Void> pay(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        Map<String, Object> payParams = new HashMap<>();
        payParams.put("id", id);
        payParams.put("payMethod", 3); // 默认余额支付
        payParams.put("payType", 2); // 默认立即支付
        return payWithMethod(payParams);
    }

    /**
     * 支付账单（支持多种支付方式和优惠券）
     * @param params 包含：id-账单ID, payMethod-支付方式(1-微信,2-支付宝,3-余额), payType-支付类型(2-立即支付,3-先付后用), couponId-优惠券ID(可选)
     */
    @PostMapping("/pay_with_method")
    @org.springframework.transaction.annotation.Transactional
    public Result<Void> payWithMethod(@RequestBody Map<String, Object> params) {
        Integer id = (Integer) params.get("id");
        Integer payMethod = (Integer) params.get("payMethod"); // 1-微信支付，2-支付宝支付，3-余额支付
        Integer payType = (Integer) params.get("payType"); // 2-立即支付，3-先付后用
        Integer couponId = params.get("couponId") != null ? (Integer) params.get("couponId") : null;

        Bill bill = billService.getById(id);
        if (bill == null) {
            return Result.error("账单不存在");
        }

        // 检查账单是否已支付
        if (bill.getPayStatus() != null && (bill.getPayStatus() == 2 || bill.getPayStatus() == 3)) {
            return Result.error("账单已支付");
        }

        // 验证支付方式
        if (payMethod == null || (payMethod != 1 && payMethod != 2 && payMethod != 3)) {
            return Result.error("支付方式无效");
        }

        // 验证支付类型
        if (payType == null || (payType != 2 && payType != 3)) {
            return Result.error("支付类型无效");
        }

        User user = userService.getById(bill.getUserId());
        if (user == null) {
            return Result.error("用户不存在");
        }

        BigDecimal originalAmount = bill.getAmount();
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal actualAmount = originalAmount;

        // 处理优惠券
        if (couponId != null) {
            // 查询用户优惠券关联记录
            QueryWrapper<UserCoupon> userCouponWrapper = new QueryWrapper<>();
            userCouponWrapper.eq("user_id", bill.getUserId());
            userCouponWrapper.eq("coupon_id", couponId);
            userCouponWrapper.eq("status", 1); // 未使用
            UserCoupon userCoupon = userCouponService.getOne(userCouponWrapper);
            
            if (userCoupon == null) {
                return Result.error("优惠券不存在或已使用");
            }

            // 查询优惠券详情
            Coupon coupon = couponService.getById(couponId);
            if (coupon == null) {
                return Result.error("优惠券不存在");
            }

            // 检查优惠券有效期
            LocalDateTime now = LocalDateTime.now();
            if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
                // 更新为已过期
                userCoupon.setStatus(3);
                userCoupon.setUpdateTime(now);
                userCouponService.updateById(userCoupon);
                return Result.error("优惠券已过期");
            }

            // 检查使用门槛
            if (coupon.getMinAmount() != null && originalAmount.compareTo(coupon.getMinAmount()) < 0) {
                return Result.error("订单金额不满足优惠券使用门槛");
            }

            // 计算优惠金额
            if (coupon.getCouponType() == 1) {
                // 满减券
                discountAmount = coupon.getDiscountAmount();
            } else if (coupon.getCouponType() == 2) {
                // 折扣券
                if (coupon.getDiscountRate() != null) {
                    discountAmount = originalAmount.multiply(coupon.getDiscountRate());
                }
            }

            // 优惠金额不能超过原金额
            if (discountAmount.compareTo(originalAmount) > 0) {
                discountAmount = originalAmount;
            }

            actualAmount = originalAmount.subtract(discountAmount);
            if (actualAmount.compareTo(BigDecimal.ZERO) < 0) {
                actualAmount = BigDecimal.ZERO;
            }

            // 更新用户优惠券状态为已使用
            userCoupon.setStatus(2); // 已使用
            userCoupon.setUseTime(now);
            userCoupon.setUpdateTime(now);
            userCouponService.updateById(userCoupon);
        }

        // 处理支付
        if (payMethod == 3) {
            // 余额支付
            BigDecimal currentBalance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;

            // 检查余额是否充足
            if (currentBalance.compareTo(actualAmount) < 0) {
                return Result.error("余额不足，当前余额：¥" + currentBalance + "，需支付金额：¥" + actualAmount);
            }

            // 扣款
            BigDecimal newBalance = currentBalance.subtract(actualAmount);
            user.setBalance(newBalance);
            user.setUpdateTime(LocalDateTime.now());
            userService.updateById(user);
        } else {
            // 微信支付或支付宝支付（模拟，实际需要调用第三方支付接口）
            // 这里只是模拟支付成功，实际项目中需要调用微信/支付宝的支付接口
        }

        // 更新账单状态
        bill.setPayMethod(payMethod);
        if (couponId != null) {
            bill.setCouponId(couponId);
        }
        bill.setDiscountAmount(discountAmount);
        bill.setActualAmount(actualAmount);
        bill.setPayStatus(payType); // 2-立即支付，3-先付后用
        bill.setPayTime(LocalDateTime.now());
        bill.setUpdateTime(LocalDateTime.now());
        billService.updateById(bill);

        String payMethodName = payMethod == 1 ? "微信支付" : (payMethod == 2 ? "支付宝支付" : "余额支付");
        String payTypeName = payType == 2 ? "立即支付" : "先付后用";
        return Result.success("支付成功（" + payMethodName + "，" + payTypeName + "）", null);
    }

    /**
     * 查询用户可用的优惠券（用户已领取且未使用的优惠券）
     */
    @PostMapping("/query_available_coupons")
    public Result<Map<String, Object>> queryAvailableCoupons(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        BigDecimal billAmount = params.get("billAmount") != null ? 
            new BigDecimal(params.get("billAmount").toString()) : null;

        if (userId == null) {
            return Result.error("用户ID不能为空");
        }

        // 查询用户已领取且未使用的优惠券
        QueryWrapper<UserCoupon> userCouponWrapper = new QueryWrapper<>();
        userCouponWrapper.eq("user_id", userId);
        userCouponWrapper.eq("status", 1); // 未使用
        List<UserCoupon> userCoupons = userCouponService.list(userCouponWrapper);

        // 获取优惠券详情并过滤
        List<Coupon> availableCoupons = new java.util.ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        
        for (UserCoupon userCoupon : userCoupons) {
            Coupon coupon = couponService.getById(userCoupon.getCouponId());
            if (coupon != null) {
                // 检查是否过期
                if (now.isAfter(coupon.getEndTime())) {
                    // 更新为已过期
                    userCoupon.setStatus(3);
                    userCoupon.setUpdateTime(now);
                    userCouponService.updateById(userCoupon);
                    continue;
                }

                // 检查使用门槛
                if (billAmount != null && coupon.getMinAmount() != null) {
                    if (billAmount.compareTo(coupon.getMinAmount()) < 0) {
                        continue; // 不满足门槛
                    }
                }

                availableCoupons.add(coupon);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("coupons", availableCoupons);
        return Result.success(data);
    }

    /**
     * 统计（充电桩总数、预约总数、充电记录总数、总收入）
     * 管理员显示全部数据，普通用户显示自己的数据
     */
    @PostMapping("/statistics")
    public Result<Map<String, Object>> statistics(@RequestBody(required = false) Map<String, Object> params) {
        Map<String, Object> data = new HashMap<>();
        
        // 处理参数为空的情况
        if (params == null) {
            params = new HashMap<>();
        }
        
        Integer userType = (Integer) params.get("userType");
        Integer userId = (Integer) params.get("userId");
        
        if (userType != null && userType == 1 && userId != null) {
            // 普通用户：显示自己的数据
            // 1. 可用充电桩数（状态为启用的充电桩）
            QueryWrapper<ChargingStation> stationWrapper = new QueryWrapper<>();
            stationWrapper.eq("status", 1);
            long availableStations = chargingStationService.count(stationWrapper);
            data.put("totalStations", availableStations);
            
            // 2. 我的预约总数
            QueryWrapper<Reservation> reservationWrapper = new QueryWrapper<>();
            reservationWrapper.eq("user_id", userId);
            long myReservations = reservationService.count(reservationWrapper);
            data.put("totalReservations", myReservations);
            
            // 3. 我的充电记录总数
            QueryWrapper<ChargingRecord> recordWrapper = new QueryWrapper<>();
            recordWrapper.eq("user_id", userId);
            long myRecords = chargingRecordService.count(recordWrapper);
            data.put("totalRecords", myRecords);
            
            // 4. 我的总消费（已支付账单的金额总和）
            QueryWrapper<Bill> billWrapper = new QueryWrapper<>();
            billWrapper.eq("user_id", userId);
            billWrapper.eq("pay_status", 2);
            List<Bill> paidBills = billService.list(billWrapper);
            BigDecimal totalCost = BigDecimal.ZERO;
            for (Bill bill : paidBills) {
                // 优先使用实际支付金额，如果没有则使用原金额
                BigDecimal amount = bill.getActualAmount() != null ? bill.getActualAmount() : bill.getAmount();
                if (amount != null) {
                    totalCost = totalCost.add(amount);
                }
            }
            data.put("totalRevenue", totalCost);
        } else {
            // 管理员：显示全部数据
            // 统计充电桩总数
            long totalStations = chargingStationService.count();
            data.put("totalStations", totalStations);
            
            // 统计预约总数
            long totalReservations = reservationService.count();
            data.put("totalReservations", totalReservations);
            
            // 统计充电记录总数
            long totalRecords = chargingRecordService.count();
            data.put("totalRecords", totalRecords);
            
            // 统计总收入（已支付账单的金额总和）
            QueryWrapper<Bill> billWrapper = new QueryWrapper<>();
            billWrapper.eq("pay_status", 2);
            List<Bill> paidBills = billService.list(billWrapper);
            BigDecimal totalRevenue = BigDecimal.ZERO;
            for (Bill bill : paidBills) {
                // 优先使用实际支付金额，如果没有则使用原金额
                BigDecimal amount = bill.getActualAmount() != null ? bill.getActualAmount() : bill.getAmount();
                if (amount != null) {
                    totalRevenue = totalRevenue.add(amount);
                }
            }
            data.put("totalRevenue", totalRevenue);
        }
        
        return Result.success(data);
    }

    /**
     * 根据用户ID查询账单
     */
    @PostMapping("/query_by_user")
    public Result<Map<String, Object>> queryByUser(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer current = (Integer) params.getOrDefault("current", 1);
        Integer size = (Integer) params.getOrDefault("size", 10);
        Page<Bill> page = new Page<>(current, size);
        QueryWrapper<Bill> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        Page<Bill> result = billService.page(page, wrapper);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 获取图表统计数据（管理员）
     */
    @PostMapping("/chart_data_admin")
    public Result<Map<String, Object>> getChartDataAdmin() {
        Map<String, Object> data = new HashMap<>();
        
        // 1. 按日期统计收入（最近7天）
        List<Map<String, Object>> revenueByDate = new java.util.ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            java.time.LocalDate date = java.time.LocalDate.now().minusDays(i);
            QueryWrapper<Bill> wrapper = new QueryWrapper<>();
            wrapper.eq("pay_status", 2);
            wrapper.ge("pay_time", date.atStartOfDay());
            wrapper.lt("pay_time", date.plusDays(1).atStartOfDay());
            List<Bill> bills = billService.list(wrapper);
            BigDecimal dayRevenue = BigDecimal.ZERO;
            for (Bill bill : bills) {
                // 优先使用实际支付金额，如果没有则使用原金额
                BigDecimal amount = bill.getActualAmount() != null ? bill.getActualAmount() : bill.getAmount();
                if (amount != null) {
                    dayRevenue = dayRevenue.add(amount);
                }
            }
            Map<String, Object> item = new HashMap<>();
            item.put("date", date.toString());
            item.put("revenue", dayRevenue);
            revenueByDate.add(item);
        }
        data.put("revenueByDate", revenueByDate);
        
        // 2. 充电桩使用统计（按充电桩统计使用次数）
        List<ChargingRecord> allRecords = chargingRecordService.list();
        Map<Integer, Long> stationUsage = allRecords.stream()
            .filter(r -> r.getStationId() != null)
            .collect(Collectors.groupingBy(ChargingRecord::getStationId, Collectors.counting()));
        
        List<Map<String, Object>> stationUsageList = new java.util.ArrayList<>();
        for (Map.Entry<Integer, Long> entry : stationUsage.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("stationId", entry.getKey());
            item.put("count", entry.getValue());
            stationUsageList.add(item);
        }
        data.put("stationUsage", stationUsageList);
        
        // 3. 预约状态统计
        List<Reservation> allReservations = reservationService.list();
        Map<Integer, Long> statusCount = allReservations.stream()
            .filter(r -> r.getStatus() != null)
            .collect(Collectors.groupingBy(Reservation::getStatus, Collectors.counting()));
        
        Map<String, Object> reservationStatus = new HashMap<>();
        reservationStatus.put("reserved", statusCount.getOrDefault(1, 0L));
        reservationStatus.put("charging", statusCount.getOrDefault(2, 0L));
        reservationStatus.put("completed", statusCount.getOrDefault(3, 0L));
        reservationStatus.put("cancelled", statusCount.getOrDefault(4, 0L));
        data.put("reservationStatus", reservationStatus);
        
        return Result.success(data);
    }

    /**
     * 获取图表统计数据（普通用户）
     */
    @PostMapping("/chart_data_user")
    public Result<Map<String, Object>> getChartDataUser(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        if (userId == null) {
            return Result.error("用户ID不能为空");
        }
        
        Map<String, Object> data = new HashMap<>();
        
        // 1. 按日期统计个人消费（最近7天）
        List<Map<String, Object>> costByDate = new java.util.ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            java.time.LocalDate date = java.time.LocalDate.now().minusDays(i);
            QueryWrapper<Bill> wrapper = new QueryWrapper<>();
            wrapper.eq("user_id", userId);
            wrapper.eq("pay_status", 2);
            wrapper.ge("pay_time", date.atStartOfDay());
            wrapper.lt("pay_time", date.plusDays(1).atStartOfDay());
            List<Bill> bills = billService.list(wrapper);
            BigDecimal dayCost = BigDecimal.ZERO;
            for (Bill bill : bills) {
                // 优先使用实际支付金额，如果没有则使用原金额
                BigDecimal amount = bill.getActualAmount() != null ? bill.getActualAmount() : bill.getAmount();
                if (amount != null) {
                    dayCost = dayCost.add(amount);
                }
            }
            Map<String, Object> item = new HashMap<>();
            item.put("date", date.toString());
            item.put("cost", dayCost);
            costByDate.add(item);
        }
        data.put("costByDate", costByDate);
        
        // 2. 个人充电次数统计（按月份，最近6个月）
        List<Map<String, Object>> chargingByMonth = new java.util.ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            java.time.LocalDate monthStart = java.time.LocalDate.now().minusMonths(i).withDayOfMonth(1);
            java.time.LocalDate monthEnd = monthStart.plusMonths(1);
            QueryWrapper<ChargingRecord> wrapper = new QueryWrapper<>();
            wrapper.eq("user_id", userId);
            wrapper.ge("start_time", monthStart.atStartOfDay());
            wrapper.lt("start_time", monthEnd.atStartOfDay());
            long count = chargingRecordService.count(wrapper);
            Map<String, Object> item = new HashMap<>();
            item.put("month", monthStart.getYear() + "-" + String.format("%02d", monthStart.getMonthValue()));
            item.put("count", count);
            chargingByMonth.add(item);
        }
        data.put("chargingByMonth", chargingByMonth);
        
        // 3. 个人充电桩使用分布（饼图）
        QueryWrapper<ChargingRecord> recordWrapper = new QueryWrapper<>();
        recordWrapper.eq("user_id", userId);
        List<ChargingRecord> userRecords = chargingRecordService.list(recordWrapper);
        Map<Integer, Long> stationUsage = userRecords.stream()
            .filter(r -> r.getStationId() != null)
            .collect(Collectors.groupingBy(ChargingRecord::getStationId, Collectors.counting()));
        
        List<Map<String, Object>> stationDistribution = new java.util.ArrayList<>();
        for (Map.Entry<Integer, Long> entry : stationUsage.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("stationId", entry.getKey());
            item.put("count", entry.getValue());
            stationDistribution.add(item);
        }
        data.put("stationDistribution", stationDistribution);
        
        return Result.success(data);
    }
}

