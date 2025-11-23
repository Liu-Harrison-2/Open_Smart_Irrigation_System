package com.strawberry.irrigation.module_control.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strawberry.irrigation.module_control.entity.IrrigationStrategy;

/**
 * 灌溉策略Mapper接口（纯 MyBatis-Plus 风格）
 * 仅继承 BaseMapper，所有查询与更新在 Service 层通过 Wrapper/实体更新实现
 */
public interface IrrigationStrategyMapper extends BaseMapper<IrrigationStrategy> {
}