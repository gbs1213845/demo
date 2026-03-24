package com.chargingstation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 优惠券实体类
 */
@Data
@TableName("coupon")
public class Coupon implements Serializable {

    /**
     * 优惠券ID
     */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * 优惠券名称
     */
    private String couponName;

    /**
     * 优惠券类型：1-满减券，2-折扣券
     */
    private Integer couponType;

    /**
     * 优惠金额（元，满减券使用）
     */
    private BigDecimal discountAmount;

    /**
     * 折扣比例（0-1之间，折扣券使用，如0.1表示9折）
     */
    private BigDecimal discountRate;

    /**
     * 使用门槛（满多少元可用，null表示无门槛）
     */
    private BigDecimal minAmount;

    /**
     * 发放总数（-1表示不限量）
     */
    private Integer totalCount;

    /**
     * 已领取数量
     */
    private Integer receivedCount;

    /**
     * 优惠券状态：1-发放中，2-已结束，3-已禁用
     */
    private Integer status;

    /**
     * 有效期开始时间
     */
    private LocalDateTime startTime;

    /**
     * 有效期结束时间
     */
    private LocalDateTime endTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}

