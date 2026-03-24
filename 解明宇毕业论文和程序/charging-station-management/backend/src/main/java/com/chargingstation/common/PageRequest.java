package com.chargingstation.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 分页请求参数类
 */
@Data
public class PageRequest implements Serializable {

    /**
     * 当前页码
     */
    private Integer current = 1;

    /**
     * 每页条数
     */
    private Integer size = 10;

    /**
     * 用户ID（用于过滤普通用户的数据）
     */
    private Integer userId;

    /**
     * 用户类型（1-普通用户，2-管理员）
     */
    private Integer userType;

    /**
     * 查询类型：recent-最近使用，most-最常使用，null-普通查询
     */
    private String queryType;
}

