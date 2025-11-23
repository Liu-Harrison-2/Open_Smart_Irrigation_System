package com.strawberry.irrigation.module_device.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strawberry.irrigation.module_device.entity.DeviceHeartbeat;

/**
 * 设备心跳记录数据访问层
 * 说明：继承 BaseMapper<DeviceHeartbeat>，提供心跳记录的CRUD能力。
 * 建议：统计/聚合查询在 Service 层通过自定义SQL或Wrapper实现。
 */
public interface DeviceHeartbeatMapper extends BaseMapper<DeviceHeartbeat> {
}