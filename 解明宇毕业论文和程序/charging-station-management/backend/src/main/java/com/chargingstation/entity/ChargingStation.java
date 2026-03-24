package com.chargingstation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 充电桩实体类
 */
@Data
@TableName("charging_station")
public class ChargingStation implements Serializable {

    /**
     * 充电桩ID
     */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * 充电桩编号
     */
    private String stationNo;

    /**
     * 充电桩名称
     */
    private String stationName;

    /**
     * 充电桩位置
     */
    private String location;

    /**
     * 充电桩类型：1-慢充，2-快充
     */
    private Integer stationType;

    /**
     * 功率（kW）
     */
    private BigDecimal power;

    /**
     * 单价（元/kWh）
     */
    private BigDecimal price;

    /**
     * 状态：1-启用，0-禁用
     */
    private Integer status;

    /**
     * 当前状态：1-空闲，2-充电中，3-故障
     */
    private Integer currentStatus;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}

