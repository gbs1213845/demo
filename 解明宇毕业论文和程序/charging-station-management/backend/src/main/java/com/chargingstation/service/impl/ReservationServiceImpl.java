package com.chargingstation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chargingstation.entity.Reservation;
import com.chargingstation.mapper.ReservationMapper;
import com.chargingstation.service.ReservationService;
import org.springframework.stereotype.Service;

/**
 * 预约记录服务实现类
 */
@Service
public class ReservationServiceImpl extends ServiceImpl<ReservationMapper, Reservation> implements ReservationService {
}

