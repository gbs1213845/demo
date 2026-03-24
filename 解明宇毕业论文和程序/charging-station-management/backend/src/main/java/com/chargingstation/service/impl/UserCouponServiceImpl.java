package com.chargingstation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chargingstation.entity.UserCoupon;
import com.chargingstation.mapper.UserCouponMapper;
import com.chargingstation.service.UserCouponService;
import org.springframework.stereotype.Service;

/**
 * 用户优惠券服务实现类
 */
@Service
public class UserCouponServiceImpl extends ServiceImpl<UserCouponMapper, UserCoupon> implements UserCouponService {
}

