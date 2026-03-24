package com.chargingstation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chargingstation.entity.Bill;
import org.apache.ibatis.annotations.Mapper;

/**
 * 账单Mapper接口
 */
@Mapper
public interface BillMapper extends BaseMapper<Bill> {
}

