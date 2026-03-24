package com.chargingstation.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chargingstation.common.PageRequest;
import com.chargingstation.common.Result;
import com.chargingstation.entity.ChargingStation;
import com.chargingstation.service.ChargingStationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 充电桩控制器
 */
@RestController
@RequestMapping("/chargingStation")
public class ChargingStationController {

    @Autowired
    private ChargingStationService chargingStationService;

    /**
     * 分页查询充电桩
     */
    @PostMapping("/query_page")
    public Result<Map<String, Object>> queryPage(@RequestBody PageRequest pageRequest) {
        Page<ChargingStation> page = new Page<>(pageRequest.getCurrent(), pageRequest.getSize());
        Page<ChargingStation> result = chargingStationService.page(page);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 根据ID删除充电桩
     */
    @PostMapping("/delete_by_id")
    public Result<Void> deleteById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        chargingStationService.removeById(id);
        return Result.success("删除成功", null);
    }

    /**
     * 保存充电桩
     */
    @PostMapping("/save")
    public Result<Void> save(@RequestBody ChargingStation chargingStation) {
        if (chargingStation.getId() == null) {
            chargingStation.setCreateTime(LocalDateTime.now());
        }
        chargingStation.setUpdateTime(LocalDateTime.now());
        chargingStationService.saveOrUpdate(chargingStation);
        return Result.success("保存成功", null);
    }

    /**
     * 根据ID查询充电桩
     */
    @PostMapping("/select_by_id")
    public Result<ChargingStation> selectById(@RequestBody Map<String, Integer> params) {
        Integer id = params.get("id");
        ChargingStation chargingStation = chargingStationService.getById(id);
        return Result.success(chargingStation);
    }

    /**
     * 查询空闲充电桩
     */
    @PostMapping("/query_available")
    public Result<Map<String, Object>> queryAvailable(@RequestBody PageRequest pageRequest) {
        Page<ChargingStation> page = new Page<>(pageRequest.getCurrent(), pageRequest.getSize());
        QueryWrapper<ChargingStation> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1).eq("current_status", 1);
        Page<ChargingStation> result = chargingStationService.page(page, wrapper);
        Map<String, Object> data = new HashMap<>();
        data.put("records", result.getRecords());
        data.put("total", result.getTotal());
        data.put("current", result.getCurrent());
        data.put("size", result.getSize());
        return Result.success(data);
    }

    /**
     * 根据ID列表批量查询充电桩
     */
    @PostMapping("/query_by_ids")
    public Result<List<ChargingStation>> queryByIds(@RequestBody Map<String, Object> params) {
        @SuppressWarnings("unchecked")
        List<Integer> ids = (List<Integer>) params.get("ids");
        if (ids == null || ids.isEmpty()) {
            return Result.success(new java.util.ArrayList<>());
        }
        List<ChargingStation> stations = chargingStationService.listByIds(ids);
        return Result.success(stations);
    }
}

