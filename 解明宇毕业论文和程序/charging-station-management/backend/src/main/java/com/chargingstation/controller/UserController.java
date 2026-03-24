package com.chargingstation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chargingstation.common.PageRequest;
import com.chargingstation.common.Result;
import com.chargingstation.entity.User;
import com.chargingstation.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户控制器
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 分页查询用户
     */
    @PostMapping("/query_page")
    public Result<Map<String, Object>> queryPage(@RequestBody PageRequest pageRequest) {
        Page<User> page = new Page<>(pageRequest.getCurrent(), pageRequest.getSize());
        Page<User> result = userService.page(page);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 根据ID删除用户
     */
    @PostMapping("/delete_by_id")
    public Result<Void> deleteById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        userService.removeById(id);
        return Result.success("删除成功", null);
    }

    /**
     * 保存用户
     */
    @PostMapping("/save")
    public Result<Void> save(@RequestBody User user) {
        try {
            // 新增用户时检查用户名是否已存在
            if (user.getId() == null) {
                QueryWrapper<User> wrapper = new QueryWrapper<>();
                wrapper.eq("username", user.getUsername());
                User existUser = userService.getOne(wrapper);
                if (existUser != null) {
                    return Result.error("用户名已存在");
                }
                user.setCreateTime(LocalDateTime.now());
            } else {
                // 更新用户时检查用户名是否与其他用户重复
                QueryWrapper<User> wrapper = new QueryWrapper<>();
                wrapper.eq("username", user.getUsername()).ne("id", user.getId());
                User existUser = userService.getOne(wrapper);
                if (existUser != null) {
                    return Result.error("用户名已存在");
                }
            }
            user.setUpdateTime(LocalDateTime.now());
            userService.saveOrUpdate(user);
            return Result.success("保存成功", null);
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("uk_username")) {
                return Result.error("用户名已存在");
            }
            return Result.error("保存失败：" + e.getMessage());
        }
    }

    /**
     * 根据ID查询用户
     */
    @PostMapping("/select_by_id")
    public Result<User> selectById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        User user = userService.getById(id);
        return Result.success(user);
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<User> login(@RequestBody Map<String, String> params) {
        String username = params.get("username");
        String password = params.get("password");
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username).eq("password", password).eq("status", 1);
        User user = userService.getOne(wrapper);
        if (user != null) {
            return Result.success(user);
        } else {
            return Result.error("用户名或密码错误");
        }
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<Void> register(@RequestBody User user) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", user.getUsername());
        User existUser = userService.getOne(wrapper);
        if (existUser != null) {
            return Result.error("用户名已存在");
        }
        user.setUserType(1);
        user.setStatus(1);
        // 新用户注册时，钱包余额默认为0
        if (user.getBalance() == null) {
            user.setBalance(java.math.BigDecimal.ZERO);
        }
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userService.save(user);
        return Result.success("注册成功", null);
    }
}

