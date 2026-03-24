package com.chargingstation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chargingstation.entity.Bill;
import com.chargingstation.mapper.BillMapper;
import com.chargingstation.service.BillService;
import org.springframework.stereotype.Service;

/**
 * 账单服务实现类
 */
@Service
public class BillServiceImpl extends ServiceImpl<BillMapper, Bill> implements BillService {
}

