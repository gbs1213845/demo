package com.chargingstation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chargingstation.common.PageRequest;
import com.chargingstation.common.Result;
import com.chargingstation.entity.Coupon;
import com.chargingstation.entity.UserCoupon;
import com.chargingstation.service.CouponService;
import com.chargingstation.service.UserCouponService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 优惠券控制器
 */
@RestController
@RequestMapping("/coupon")
public class CouponController {

    @Autowired
    private CouponService couponService;

    @Autowired
    private UserCouponService userCouponService;

    /**
     * 分页查询优惠券（管理员）
     */
    @PostMapping("/query_page")
    public Result<Map<String, Object>> queryPage(@RequestBody PageRequest pageRequest) {
        Page<Coupon> page = new Page<>(pageRequest.getCurrent(), pageRequest.getSize());
        Page<Coupon> result = couponService.page(page);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 保存优惠券（管理员发放）
     */
    @PostMapping("/save")
    @Transactional
    public Result<Void> save(@RequestBody Coupon coupon) {
        if (coupon.getId() == null) {
            // 新增优惠券
            if (coupon.getTotalCount() == null) {
                coupon.setTotalCount(-1); // 默认不限量
            }
            if (coupon.getReceivedCount() == null) {
                coupon.setReceivedCount(0);
            }
            if (coupon.getStatus() == null) {
                coupon.setStatus(1); // 默认发放中
            }
            coupon.setCreateTime(LocalDateTime.now());
        }
        coupon.setUpdateTime(LocalDateTime.now());
        couponService.saveOrUpdate(coupon);
        return Result.success("保存成功", null);
    }

    /**
     * 根据ID删除优惠券
     */
    @PostMapping("/delete_by_id")
    public Result<Void> deleteById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        couponService.removeById(id);
        return Result.success("删除成功", null);
    }

    /**
     * 根据ID查询优惠券
     */
    @PostMapping("/select_by_id")
    public Result<Coupon> selectById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        Coupon coupon = couponService.getById(id);
        return Result.success(coupon);
    }

    /**
     * 查询可领取的优惠券（用户）
     */
    @PostMapping("/query_available")
    public Result<Map<String, Object>> queryAvailable(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer current = (Integer) params.getOrDefault("current", 1);
        Integer size = (Integer) params.getOrDefault("size", 10);

        Page<Coupon> page = new Page<>(current, size);
        QueryWrapper<Coupon> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1); // 发放中
        wrapper.ge("end_time", LocalDateTime.now()); // 未过期
        wrapper.le("start_time", LocalDateTime.now()); // 已生效
        wrapper.orderByDesc("create_time");

        Page<Coupon> result = couponService.page(page, wrapper);

        // 检查用户是否已领取
        List<Coupon> records = result.getRecords();
        if (userId != null) {
            for (Coupon coupon : records) {
                QueryWrapper<UserCoupon> userCouponWrapper = new QueryWrapper<>();
                userCouponWrapper.eq("user_id", userId);
                userCouponWrapper.eq("coupon_id", coupon.getId());
                userCouponWrapper.in("status", 1, 2); // 未使用或已使用
                long count = userCouponService.count(userCouponWrapper);
                coupon.setReceivedCount((int) count); // 临时存储是否已领取（0-未领取，>0-已领取）
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 用户领取优惠券
     */
    @PostMapping("/receive")
    @Transactional
    public Result<Void> receive(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer couponId = (Integer) params.get("couponId");

        if (userId == null || couponId == null) {
            return Result.error("参数错误");
        }

        // 查询优惠券
        Coupon coupon = couponService.getById(couponId);
        if (coupon == null) {
            return Result.error("优惠券不存在");
        }

        // 检查优惠券状态
        if (coupon.getStatus() != 1) {
            return Result.error("优惠券已结束发放");
        }

        // 检查有效期
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(coupon.getStartTime()) || now.isAfter(coupon.getEndTime())) {
            return Result.error("优惠券不在有效期内");
        }

        // 检查是否还有剩余数量
        if (coupon.getTotalCount() != null && coupon.getTotalCount() > 0) {
            if (coupon.getReceivedCount() >= coupon.getTotalCount()) {
                return Result.error("优惠券已被领完");
            }
        }

        // 检查用户是否已领取
        QueryWrapper<UserCoupon> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("coupon_id", couponId);
        wrapper.in("status", 1, 2); // 未使用或已使用
        long count = userCouponService.count(wrapper);
        if (count > 0) {
            return Result.error("您已领取过该优惠券");
        }

        // 创建用户优惠券记录
        UserCoupon userCoupon = new UserCoupon();
        userCoupon.setUserId(userId);
        userCoupon.setCouponId(couponId);
        userCoupon.setStatus(1); // 未使用
        userCoupon.setReceiveTime(LocalDateTime.now());
        userCoupon.setCreateTime(LocalDateTime.now());
        userCoupon.setUpdateTime(LocalDateTime.now());
        userCouponService.save(userCoupon);

        // 更新优惠券已领取数量
        coupon.setReceivedCount((coupon.getReceivedCount() != null ? coupon.getReceivedCount() : 0) + 1);
        coupon.setUpdateTime(LocalDateTime.now());
        couponService.updateById(coupon);

        return Result.success("领取成功", null);
    }

    /**
     * 查询用户的优惠券
     */
    @PostMapping("/query_user_coupons")
    public Result<Map<String, Object>> queryUserCoupons(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer status = (Integer) params.get("status"); // 1-未使用，2-已使用，3-已过期
        Integer current = (Integer) params.getOrDefault("current", 1);
        Integer size = (Integer) params.getOrDefault("size", 10);

        if (userId == null) {
            return Result.error("用户ID不能为空");
        }

        Page<UserCoupon> page = new Page<>(current, size);
        QueryWrapper<UserCoupon> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("receive_time");

        Page<UserCoupon> result = userCouponService.page(page, wrapper);

        // 关联查询优惠券详情
        List<UserCoupon> records = result.getRecords();
        for (UserCoupon userCoupon : records) {
            Coupon coupon = couponService.getById(userCoupon.getCouponId());
            if (coupon != null) {
                // 检查是否过期
                if (userCoupon.getStatus() == 1 && LocalDateTime.now().isAfter(coupon.getEndTime())) {
                    userCoupon.setStatus(3); // 已过期
                    userCoupon.setUpdateTime(LocalDateTime.now());
                    userCouponService.updateById(userCoupon);
                }
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 查询用户的优惠券详情（包含优惠券信息）
     */
    @PostMapping("/query_user_coupons_detail")
    public Result<Map<String, Object>> queryUserCouponsDetail(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        Integer status = (Integer) params.get("status");
        Integer current = (Integer) params.getOrDefault("current", 1);
        Integer size = (Integer) params.getOrDefault("size", 10);

        if (userId == null) {
            return Result.error("用户ID不能为空");
        }

        Page<UserCoupon> page = new Page<>(current, size);
        QueryWrapper<UserCoupon> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("receive_time");

        Page<UserCoupon> result = userCouponService.page(page, wrapper);

        // 关联查询优惠券详情
        List<Map<String, Object>> records = new java.util.ArrayList<>();
        for (UserCoupon userCoupon : result.getRecords()) {
            Coupon coupon = couponService.getById(userCoupon.getCouponId());
            if (coupon != null) {
                // 检查是否过期
                if (userCoupon.getStatus() == 1 && LocalDateTime.now().isAfter(coupon.getEndTime())) {
                    userCoupon.setStatus(3);
                    userCoupon.setUpdateTime(LocalDateTime.now());
                    userCouponService.updateById(userCoupon);
                }

                Map<String, Object> item = new HashMap<>();
                item.put("userCoupon", userCoupon);
                item.put("coupon", coupon);
                records.add(item);
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }
}

