package com.strawberry.irrigation.module_control.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.strawberry.irrigation.module_control.entity.AIDecisionLog;

/**
 * AI决策日志Mapper接口（纯 MyBatis-Plus 风格）
 * 仅继承 BaseMapper，所有查询在 Service 层通过 Wrapper 实现
 */
public interface AIDecisionLogMapper extends BaseMapper<AIDecisionLog> {
}