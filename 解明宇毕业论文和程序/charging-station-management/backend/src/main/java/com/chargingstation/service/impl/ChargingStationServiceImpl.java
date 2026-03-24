package com.chargingstation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chargingstation.entity.ChargingStation;
import com.chargingstation.mapper.ChargingStationMapper;
import com.chargingstation.service.ChargingStationService;
import org.springframework.stereotype.Service;

/**
 * 充电桩服务实现类
 */
@Service
public class ChargingStationServiceImpl extends ServiceImpl<ChargingStationMapper, ChargingStation> implements ChargingStationService {
}

