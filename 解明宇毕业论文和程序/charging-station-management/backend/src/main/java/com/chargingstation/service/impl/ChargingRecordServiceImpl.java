package com.chargingstation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chargingstation.entity.ChargingRecord;
import com.chargingstation.mapper.ChargingRecordMapper;
import com.chargingstation.service.ChargingRecordService;
import org.springframework.stereotype.Service;

/**
 * 充电记录服务实现类
 */
@Service
public class ChargingRecordServiceImpl extends ServiceImpl<ChargingRecordMapper, ChargingRecord> implements ChargingRecordService {
}

