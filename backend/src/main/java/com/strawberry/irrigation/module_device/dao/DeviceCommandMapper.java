package com.strawberry.irrigation.module_device.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strawberry.irrigation.module_device.entity.DeviceCommand;

/**
 * 设备命令数据访问层
 * 说明：继承 BaseMapper<DeviceCommand>，提供命令的增删改查。
 * 建议：复杂筛选与分页在 Service 层借助 QueryWrapper 完成。
 */
public interface DeviceCommandMapper extends BaseMapper<DeviceCommand> {
}