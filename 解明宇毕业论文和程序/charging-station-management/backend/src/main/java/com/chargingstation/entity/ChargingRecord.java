package com.chargingstation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 充电记录实体类
 */
@Data
@TableName("charging_record")
public class ChargingRecord implements Serializable {

    /**
     * 记录ID
     */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * 用户ID
     */
    private Integer userId;

    /**
     * 充电桩ID
     */
    private Integer stationId;

    /**
     * 预约ID
     */
    private Integer reservationId;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 充电时长（分钟）
     */
    private Integer duration;

    /**
     * 充电量（kWh）
     */
    private BigDecimal chargingAmount;

    /**
     * 单价（元/kWh）
     */
    private BigDecimal price;

    /**
     * 总费用（元）
     */
    private BigDecimal totalCost;

    /**
     * 状态：1-充电中，2-已完成，3-已取消
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}

