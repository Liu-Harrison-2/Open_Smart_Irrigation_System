package com.strawberry.irrigation.module_device.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strawberry.irrigation.module_device.entity.Device;

/**
 * 设备数据访问层
 * 基于 MyBatis-Plus 的 BaseMapper，提供标准 CRUD。
 * 复杂查询建议在 Service 层使用 QueryWrapper/LambdaQuery 构建。
 */
public interface DeviceMapper extends BaseMapper<Device> {
    // 继承BaseMapper即可获得CRUD能力
}