package com.chargingstation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 账单实体类
 */
@Data
@TableName("bill")
public class Bill implements Serializable {

    /**
     * 账单ID
     */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 充电记录ID
     */
    private Integer recordId;

    /**
     * 账单编号
     */
    private String billNo;

    /**
     * 账单金额（元）
     */
    private BigDecimal amount;

    /**
     * 支付状态：1-未支付，2-已支付，3-先付后用（已预支付）
     */
    private Integer payStatus;

    /**
     * 支付方式：1-微信支付，2-支付宝支付，3-余额支付
     */
    private Integer payMethod;

    /**
     * 优惠券ID
     */
    private Integer couponId;

    /**
     * 优惠金额（元）
     */
    private BigDecimal discountAmount;

    /**
     * 实际支付金额（元，原金额-优惠金额）
     */
    private BigDecimal actualAmount;

    /**
     * 支付时间
     */
    private LocalDateTime payTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}

