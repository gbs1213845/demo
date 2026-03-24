package com.chargingstation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chargingstation.entity.Coupon;
import com.chargingstation.mapper.CouponMapper;
import com.chargingstation.service.CouponService;
import org.springframework.stereotype.Service;

/**
 * 优惠券服务实现类
 */
@Service
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon> implements CouponService {
}

