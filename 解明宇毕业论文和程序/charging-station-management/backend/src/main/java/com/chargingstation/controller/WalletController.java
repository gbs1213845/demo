package com.chargingstation.controller;

import com.chargingstation.common.Result;
import com.chargingstation.entity.User;
import com.chargingstation.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 钱包控制器
 */
@RestController
@RequestMapping("/wallet")
public class WalletController {

    @Autowired
    private UserService userService;

    /**
     * 查询用户余额
     */
    @PostMapping("/get_balance")
    public Result<Map<String, Object>> getBalance(@RequestBody Map<String, Integer> params) {
        Integer userId = params.get("userId");
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("balance", user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO);
        return Result.success(data);
    }

    /**
     * 管理员给用户充值
     */
    @PostMapping("/recharge")
    @Transactional
    public Result<Map<String, Object>> recharge(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        BigDecimal amount = new BigDecimal(params.get("amount").toString());
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return Result.error("充值金额必须大于0");
        }
        
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        
        // 更新余额
        BigDecimal currentBalance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
        BigDecimal newBalance = currentBalance.add(amount);
        user.setBalance(newBalance);
        user.setUpdateTime(LocalDateTime.now());
        userService.updateById(user);
        
        Map<String, Object> data = new HashMap<>();
        data.put("balance", newBalance);
        return Result.success("充值成功", data);
    }

    /**
     * 扣款（支付时调用）
     */
    @PostMapping("/deduct")
    @Transactional
    public Result<Map<String, Object>> deduct(@RequestBody Map<String, Object> params) {
        Integer userId = (Integer) params.get("userId");
        BigDecimal amount = new BigDecimal(params.get("amount").toString());
        
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            return Result.error("扣款金额必须大于0");
        }
        
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        
        BigDecimal currentBalance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
        
        // 检查余额是否充足
        if (currentBalance.compareTo(amount) < 0) {
            return Result.error("余额不足，当前余额：¥" + currentBalance);
        }
        
        // 扣款
        BigDecimal newBalance = currentBalance.subtract(amount);
        user.setBalance(newBalance);
        user.setUpdateTime(LocalDateTime.now());
        userService.updateById(user);
        
        Map<String, Object> data = new HashMap<>();
        data.put("balance", newBalance);
        return Result.success("扣款成功", data);
    }
}

