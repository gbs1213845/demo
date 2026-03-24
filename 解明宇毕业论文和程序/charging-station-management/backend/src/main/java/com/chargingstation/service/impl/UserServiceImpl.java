package com.chargingstation.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.chargingstation.entity.User;
import com.chargingstation.mapper.UserMapper;
import com.chargingstation.service.UserService;
import org.springframework.stereotype.Service;

/**
 * 用户服务实现类
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
}

