package com.chargingstation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chargingstation.entity.ChargingRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 充电记录Mapper接口
 */
@Mapper
public interface ChargingRecordMapper extends BaseMapper<ChargingRecord> {
}

