package com.strawberry.irrigation.module_control.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strawberry.irrigation.module_control.entity.IrrigationCommand;

/**
 * 灌溉命令Mapper接口（纯 MyBatis-Plus 风格）
 * 仅继承 BaseMapper，所有查询与更新在 Service 层通过 Wrapper/实体更新实现
 */
public interface IrrigationCommandMapper extends BaseMapper<IrrigationCommand> {
}