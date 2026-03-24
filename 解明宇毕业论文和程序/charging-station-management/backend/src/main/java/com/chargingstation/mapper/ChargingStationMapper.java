package com.chargingstation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chargingstation.entity.ChargingStation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 充电桩Mapper接口
 */
@Mapper
public interface ChargingStationMapper extends BaseMapper<ChargingStation> {
}

