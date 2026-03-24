package com.chargingstation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chargingstation.entity.Reservation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 预约记录Mapper接口
 */
@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {
}

