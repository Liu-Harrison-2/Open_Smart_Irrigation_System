-- PostgreSQL用户管理模块数据库表结构

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email VARCHAR(100) UNIQUE,
    real_name VARCHAR(100) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    user_type VARCHAR(20) NOT NULL DEFAULT 'FARMER',
    status VARCHAR(20) NOT NULL DEFAULT 'INACTIVE',
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    remark TEXT,

    -- 约束检查
    CONSTRAINT chk_user_type CHECK (user_type IN ('ADMIN', 'FARMER')),
    CONSTRAINT chk_user_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'BANNED')),
    CONSTRAINT chk_phone_format CHECK (phone_number ~ '^1[3-9]\d{9}$')
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_user_type ON users(user_type);
CREATE INDEX IF NOT EXISTS idx_users_status ON users(status);
CREATE INDEX IF NOT EXISTS idx_users_created_at ON users(created_at);

-- 创建更新时间函数
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

-- 创建用户表的更新时间触发器
DROP TRIGGER IF EXISTS update_users_updated_at ON users;
CREATE TRIGGER update_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- 添加表和字段注释
COMMENT ON TABLE users IS '用户表';
COMMENT ON COLUMN users.id IS '用户ID';
COMMENT ON COLUMN users.username IS '用户名';
COMMENT ON COLUMN users.password_hash IS '密码哈希';
COMMENT ON COLUMN users.email IS '邮箱';
COMMENT ON COLUMN users.real_name IS '真实姓名';
COMMENT ON COLUMN users.phone_number IS '手机号';
COMMENT ON COLUMN users.user_type IS '用户类型';
COMMENT ON COLUMN users.status IS '用户状态';
COMMENT ON COLUMN users.is_verified IS '是否验证';
COMMENT ON COLUMN users.created_at IS '创建时间';
COMMENT ON COLUMN users.updated_at IS '更新时间';
COMMENT ON COLUMN users.remark IS '备注';

-- ========================================
-- 认证授权模块数据库表结构
-- ========================================

-- 创建刷新令牌表
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    is_revoked BOOLEAN DEFAULT FALSE,
    device_info VARCHAR(255),
    ip_address INET,
    user_agent TEXT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMPTZ,
    revoked_reason VARCHAR(100),
    CONSTRAINT fk_refresh_tokens_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_token_hash ON refresh_tokens(token_hash);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_id ON refresh_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires_at ON refresh_tokens(expires_at);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_is_revoked ON refresh_tokens(is_revoked);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_created_at ON refresh_tokens(created_at);

-- 创建刷新令牌表的更新时间触发器
DROP TRIGGER IF EXISTS update_refresh_tokens_updated_at ON refresh_tokens;
CREATE TRIGGER update_refresh_tokens_updated_at
    BEFORE UPDATE ON refresh_tokens
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- 添加表和字段注释
COMMENT ON TABLE refresh_tokens IS '刷新令牌表';
COMMENT ON COLUMN refresh_tokens.id IS '令牌ID';
COMMENT ON COLUMN refresh_tokens.token_hash IS '令牌哈希值（SHA-256）';
COMMENT ON COLUMN refresh_tokens.user_id IS '关联用户ID';
COMMENT ON COLUMN refresh_tokens.expires_at IS '令牌过期时间';
COMMENT ON COLUMN refresh_tokens.is_revoked IS '是否已撤销';
COMMENT ON COLUMN refresh_tokens.device_info IS '设备信息';
COMMENT ON COLUMN refresh_tokens.ip_address IS 'IP地址';
COMMENT ON COLUMN refresh_tokens.user_agent IS '用户代理信息';
COMMENT ON COLUMN refresh_tokens.created_at IS '创建时间';
COMMENT ON COLUMN refresh_tokens.updated_at IS '更新时间';
COMMENT ON COLUMN refresh_tokens.revoked_at IS '撤销时间';
COMMENT ON COLUMN refresh_tokens.revoked_reason IS '撤销原因';

-- 创建用于清理过期令牌的函数
CREATE OR REPLACE FUNCTION cleanup_expired_refresh_tokens()
RETURNS INTEGER AS $$
DECLARE
    deleted_count INTEGER;
BEGIN
    DELETE FROM refresh_tokens 
    WHERE expires_at < CURRENT_TIMESTAMP 
       OR (is_revoked = TRUE AND revoked_at < CURRENT_TIMESTAMP - INTERVAL '7 days');
    
    GET DIAGNOSTICS deleted_count = ROW_COUNT;
    
    -- 记录清理日志
    INSERT INTO system_logs (level, message, module, created_at)
    VALUES ('INFO', 
            'Cleaned up ' || deleted_count || ' expired/revoked refresh tokens',
            'AUTH_CLEANUP',
            CURRENT_TIMESTAMP);
    
    RETURN deleted_count;
END;
$$ LANGUAGE plpgsql;

-- 创建系统日志表（如果不存在）
CREATE TABLE IF NOT EXISTS system_logs (
    id BIGSERIAL PRIMARY KEY,
    level VARCHAR(10) NOT NULL,
    message TEXT NOT NULL,
    module VARCHAR(50),
    user_id BIGINT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_system_logs_user_id FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- 创建系统日志表的索引
CREATE INDEX IF NOT EXISTS idx_system_logs_level ON system_logs(level);
CREATE INDEX IF NOT EXISTS idx_system_logs_module ON system_logs(module);
CREATE INDEX IF NOT EXISTS idx_system_logs_created_at ON system_logs(created_at);
CREATE INDEX IF NOT EXISTS idx_system_logs_user_id ON system_logs(user_id);

-- 添加系统日志表注释
COMMENT ON TABLE system_logs IS '系统日志表';
COMMENT ON COLUMN system_logs.id IS '日志ID';
COMMENT ON COLUMN system_logs.level IS '日志级别（INFO, WARN, ERROR）';
COMMENT ON COLUMN system_logs.message IS '日志内容';
COMMENT ON COLUMN system_logs.module IS '产生日志的模块名';
COMMENT ON COLUMN system_logs.user_id IS '关联的用户ID（可选）';
COMMENT ON COLUMN system_logs.created_at IS '日志时间戳';

-- ========================================
-- 设备管理模块数据库表结构
-- ========================================

-- 设备主表
CREATE TABLE IF NOT EXISTS devices (
    id BIGSERIAL PRIMARY KEY,
    device_uid VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(20) NOT NULL,           -- GATEWAY/CONTROLLER/VALVE/PUMP/SENSOR
    status VARCHAR(20) NOT NULL DEFAULT 'INACTIVE', -- ONLINE/OFFLINE/INACTIVE/FAULT
    zone_name VARCHAR(100),              -- 业务上的分区名称（暂不建外键）
    location VARCHAR(255),               -- 安装位置描述
    install_point VARCHAR(100),          -- 安装点编号或标识
    firmware_version VARCHAR(50),
    network_type VARCHAR(20),            -- LTE/WIFI/ETH/NONE
    power_type VARCHAR(20),              -- AC/DC/SOLAR/BATTERY
    last_heartbeat TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    remark TEXT,

    CONSTRAINT chk_device_type CHECK (type IN ('GATEWAY','CONTROLLER','VALVE','PUMP','SENSOR')),
    CONSTRAINT chk_device_status CHECK (status IN ('ONLINE','OFFLINE','INACTIVE','FAULT')),
    CONSTRAINT chk_network_type CHECK (network_type IS NULL OR network_type IN ('LTE','WIFI','ETH','NONE')),
    CONSTRAINT chk_power_type CHECK (power_type IS NULL OR power_type IN ('AC','DC','SOLAR','BATTERY'))
);

CREATE INDEX IF NOT EXISTS idx_devices_uid ON devices(device_uid);
CREATE INDEX IF NOT EXISTS idx_devices_status ON devices(status);
CREATE INDEX IF NOT EXISTS idx_devices_zone ON devices(zone_name);
CREATE INDEX IF NOT EXISTS idx_devices_last_hb ON devices(last_heartbeat);

-- 创建设备表的更新时间触发器
DROP TRIGGER IF EXISTS update_devices_updated_at ON devices;
CREATE TRIGGER update_devices_updated_at
    BEFORE UPDATE ON devices
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

COMMENT ON TABLE devices IS '设备主表';
COMMENT ON COLUMN devices.device_uid IS '设备唯一标识（设备端/工厂写入）';
COMMENT ON COLUMN devices.type IS '设备类型';
COMMENT ON COLUMN devices.status IS '设备状态';
COMMENT ON COLUMN devices.zone_name IS '业务分区名称';
COMMENT ON COLUMN devices.install_point IS '安装点标识';
COMMENT ON COLUMN devices.network_type IS '网络类型';
COMMENT ON COLUMN devices.power_type IS '供电类型';

-- 注意：设备心跳记录表已迁移到TimescaleDB时序数据库
-- 请参考 timescale_schema.sql 文件

-- 注意：设备控制命令表已迁移到灌溉控制模块
-- 原 device_commands 表功能已被 irrigation_commands 表替代
-- 请参考 irrigation_commands 表获取完整的命令管理功能

-- ========================================
-- 数据库架构说明
-- ========================================

-- 本文件包含PostgreSQL业务数据库的表结构，主要存储：
-- 1. 用户管理相关表：users, refresh_tokens
-- 2. 系统日志表：system_logs  
-- 3. 设备管理相关表：devices（设备控制命令功能已迁移到灌溉控制模块）

-- 时序数据表已迁移到TimescaleDB数据库，包括：
-- 1. 设备心跳记录表：device_heartbeats
-- 2. 传感器数据表：sensor_data
-- 3. 灌溉记录表：irrigation_records
-- 
-- 请参考 timescale_schema.sql 文件获取时序表的完整定义和优化配置

-- 注意：传感器数据表已迁移到TimescaleDB时序数据库
-- 请参考 timescale_schema.sql 文件

-- 注意：灌溉记录表已迁移到TimescaleDB时序数据库
-- 请参考 timescale_schema.sql 文件

-- ========================================
-- 灌溉控制模块数据库表结构
-- ========================================

-- 灌溉控制命令表
CREATE TABLE IF NOT EXISTS irrigation_commands (
    id BIGSERIAL PRIMARY KEY,
    device_id BIGINT NOT NULL,
    device_uid VARCHAR(64) NOT NULL,
    command_type VARCHAR(50) NOT NULL,   -- START_IRRIGATION/STOP_IRRIGATION/EMERGENCY_STOP/SET_SCHEDULE/UPDATE_CONFIG
    command_payload JSONB,               -- 命令参数（如持续时间、强度等）
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING/SENT/ACKNOWLEDGED/COMPLETED/FAILED/CANCELLED/TIMEOUT
    requested_by BIGINT,                 -- 发起人（用户ID）
    requested_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    sent_at TIMESTAMPTZ,
    acknowledged_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    result_message TEXT,
    ai_decision_type VARCHAR(30),        -- MANUAL/EDGE_AI/WEATHER_AI/HYBRID_AI/RULE_BASED
    ai_confidence DECIMAL(5,4),          -- AI决策置信度 (0.0000-1.0000)
    retry_count INTEGER NOT NULL DEFAULT 0,
    max_retry_count INTEGER NOT NULL DEFAULT 3,
    timeout_seconds INTEGER NOT NULL DEFAULT 300,
    mqtt_message_id VARCHAR(100),        -- MQTT消息ID
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    priority INTEGER NOT NULL DEFAULT 5, -- 优先级 1-10，数字越小优先级越高
    is_test BOOLEAN NOT NULL DEFAULT FALSE,
    remarks TEXT,

    CONSTRAINT fk_irrigation_commands_device_id FOREIGN KEY (device_id) REFERENCES devices(id) ON DELETE CASCADE,
    CONSTRAINT fk_irrigation_commands_requested_by FOREIGN KEY (requested_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_irrigation_command_type CHECK (command_type IN ('START_IRRIGATION','STOP_IRRIGATION','EMERGENCY_STOP','SET_SCHEDULE','UPDATE_CONFIG')),
    CONSTRAINT chk_irrigation_command_status CHECK (status IN ('PENDING','SENT','ACKNOWLEDGED','COMPLETED','FAILED','CANCELLED','TIMEOUT')),
    CONSTRAINT chk_ai_decision_type CHECK (ai_decision_type IS NULL OR ai_decision_type IN ('MANUAL','EDGE_AI','WEATHER_AI','HYBRID_AI','RULE_BASED')),
    CONSTRAINT chk_ai_confidence CHECK (ai_confidence IS NULL OR (ai_confidence >= 0.0000 AND ai_confidence <= 1.0000)),
    CONSTRAINT chk_priority CHECK (priority >= 1 AND priority <= 10),
    CONSTRAINT chk_retry_count CHECK (retry_count >= 0),
    CONSTRAINT chk_max_retry_count CHECK (max_retry_count >= 0),
    CONSTRAINT chk_timeout_seconds CHECK (timeout_seconds > 0)
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_irrigation_commands_device_id ON irrigation_commands(device_id);
CREATE INDEX IF NOT EXISTS idx_irrigation_commands_device_uid ON irrigation_commands(device_uid);
CREATE INDEX IF NOT EXISTS idx_irrigation_commands_status ON irrigation_commands(status);
CREATE INDEX IF NOT EXISTS idx_irrigation_commands_requested_at ON irrigation_commands(requested_at);
CREATE INDEX IF NOT EXISTS idx_irrigation_commands_ai_decision_type ON irrigation_commands(ai_decision_type);
CREATE INDEX IF NOT EXISTS idx_irrigation_commands_priority ON irrigation_commands(priority);
CREATE INDEX IF NOT EXISTS idx_irrigation_commands_is_test ON irrigation_commands(is_test);

-- 创建灌溉命令表的更新时间触发器
DROP TRIGGER IF EXISTS update_irrigation_commands_updated_at ON irrigation_commands;
CREATE TRIGGER update_irrigation_commands_updated_at
    BEFORE UPDATE ON irrigation_commands
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- 添加表和字段注释
COMMENT ON TABLE irrigation_commands IS '灌溉控制命令表';
COMMENT ON COLUMN irrigation_commands.id IS '命令ID';
COMMENT ON COLUMN irrigation_commands.device_id IS '设备ID';
COMMENT ON COLUMN irrigation_commands.device_uid IS '设备唯一标识';
COMMENT ON COLUMN irrigation_commands.command_type IS '命令类型';
COMMENT ON COLUMN irrigation_commands.command_payload IS '命令参数（JSON格式）';
COMMENT ON COLUMN irrigation_commands.status IS '命令状态';
COMMENT ON COLUMN irrigation_commands.requested_by IS '发起人用户ID';
COMMENT ON COLUMN irrigation_commands.ai_decision_type IS 'AI决策类型';
COMMENT ON COLUMN irrigation_commands.ai_confidence IS 'AI决策置信度';
COMMENT ON COLUMN irrigation_commands.retry_count IS '重试次数';
COMMENT ON COLUMN irrigation_commands.max_retry_count IS '最大重试次数';
COMMENT ON COLUMN irrigation_commands.timeout_seconds IS '超时时间（秒）';
COMMENT ON COLUMN irrigation_commands.mqtt_message_id IS 'MQTT消息ID';
COMMENT ON COLUMN irrigation_commands.priority IS '优先级（1-10）';
COMMENT ON COLUMN irrigation_commands.is_test IS '是否为测试命令';

-- AI决策日志表
CREATE TABLE IF NOT EXISTS ai_decision_logs (
    id BIGSERIAL PRIMARY KEY,
    device_id BIGINT NOT NULL,
    device_uid VARCHAR(64) NOT NULL,
    decision_type VARCHAR(30) NOT NULL,  -- EDGE_AI/WEATHER_AI/HYBRID_AI/RULE_BASED
    input_data JSONB NOT NULL,           -- 输入数据（传感器数据、天气数据等）
    decision_result JSONB NOT NULL,      -- 决策结果
    confidence_score DECIMAL(5,4),       -- 置信度分数
    recommended_duration INTEGER,        -- 推荐灌溉时长（秒）
    recommended_intensity DECIMAL(5,2),  -- 推荐灌溉强度（0-100%）
    decision_reason TEXT,                -- 决策原因说明
    model_version VARCHAR(50),           -- 使用的模型版本
    processing_time_ms INTEGER,          -- 处理时间（毫秒）
    sensor_data_snapshot JSONB,          -- 传感器数据快照
    weather_data_snapshot JSONB,         -- 天气数据快照
    historical_data_snapshot JSONB,      -- 历史数据快照
    user_feedback VARCHAR(20),           -- 用户反馈 POSITIVE/NEGATIVE/NEUTRAL
    execution_result VARCHAR(20),        -- 执行结果 SUCCESS/FAILED/CANCELLED
    irrigation_command_id BIGINT,        -- 关联的灌溉命令ID
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    environment_context JSONB,           -- 环境上下文信息
    decision_label VARCHAR(50),          -- 决策标签（用于训练）
    remarks TEXT,

    CONSTRAINT fk_ai_decision_logs_device_id FOREIGN KEY (device_id) REFERENCES devices(id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_decision_logs_irrigation_command_id FOREIGN KEY (irrigation_command_id) REFERENCES irrigation_commands(id) ON DELETE SET NULL,
    CONSTRAINT chk_ai_decision_type CHECK (decision_type IN ('EDGE_AI','WEATHER_AI','HYBRID_AI','RULE_BASED')),
    CONSTRAINT chk_confidence_score CHECK (confidence_score IS NULL OR (confidence_score >= 0.0000 AND confidence_score <= 1.0000)),
    CONSTRAINT chk_recommended_intensity CHECK (recommended_intensity IS NULL OR (recommended_intensity >= 0.00 AND recommended_intensity <= 100.00)),
    CONSTRAINT chk_user_feedback CHECK (user_feedback IS NULL OR user_feedback IN ('POSITIVE','NEGATIVE','NEUTRAL')),
    CONSTRAINT chk_execution_result CHECK (execution_result IS NULL OR execution_result IN ('SUCCESS','FAILED','CANCELLED')),
    CONSTRAINT chk_processing_time CHECK (processing_time_ms IS NULL OR processing_time_ms >= 0),
    CONSTRAINT chk_recommended_duration CHECK (recommended_duration IS NULL OR recommended_duration > 0)
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_ai_decision_logs_device_id ON ai_decision_logs(device_id);
CREATE INDEX IF NOT EXISTS idx_ai_decision_logs_device_uid ON ai_decision_logs(device_uid);
CREATE INDEX IF NOT EXISTS idx_ai_decision_logs_decision_type ON ai_decision_logs(decision_type);
CREATE INDEX IF NOT EXISTS idx_ai_decision_logs_created_at ON ai_decision_logs(created_at);
CREATE INDEX IF NOT EXISTS idx_ai_decision_logs_confidence_score ON ai_decision_logs(confidence_score);
CREATE INDEX IF NOT EXISTS idx_ai_decision_logs_user_feedback ON ai_decision_logs(user_feedback);
CREATE INDEX IF NOT EXISTS idx_ai_decision_logs_execution_result ON ai_decision_logs(execution_result);
CREATE INDEX IF NOT EXISTS idx_ai_decision_logs_irrigation_command_id ON ai_decision_logs(irrigation_command_id);

-- 创建AI决策日志表的更新时间触发器
DROP TRIGGER IF EXISTS update_ai_decision_logs_updated_at ON ai_decision_logs;
CREATE TRIGGER update_ai_decision_logs_updated_at
    BEFORE UPDATE ON ai_decision_logs
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- 添加表和字段注释
COMMENT ON TABLE ai_decision_logs IS 'AI决策日志表';
COMMENT ON COLUMN ai_decision_logs.id IS '日志ID';
COMMENT ON COLUMN ai_decision_logs.device_id IS '设备ID';
COMMENT ON COLUMN ai_decision_logs.device_uid IS '设备唯一标识';
COMMENT ON COLUMN ai_decision_logs.decision_type IS 'AI决策类型';
COMMENT ON COLUMN ai_decision_logs.input_data IS '输入数据（JSON格式）';
COMMENT ON COLUMN ai_decision_logs.decision_result IS '决策结果（JSON格式）';
COMMENT ON COLUMN ai_decision_logs.confidence_score IS '置信度分数';
COMMENT ON COLUMN ai_decision_logs.recommended_duration IS '推荐灌溉时长（秒）';
COMMENT ON COLUMN ai_decision_logs.recommended_intensity IS '推荐灌溉强度（百分比）';
COMMENT ON COLUMN ai_decision_logs.decision_reason IS '决策原因说明';
COMMENT ON COLUMN ai_decision_logs.model_version IS '使用的模型版本';
COMMENT ON COLUMN ai_decision_logs.processing_time_ms IS '处理时间（毫秒）';
COMMENT ON COLUMN ai_decision_logs.user_feedback IS '用户反馈';
COMMENT ON COLUMN ai_decision_logs.execution_result IS '执行结果';
COMMENT ON COLUMN ai_decision_logs.irrigation_command_id IS '关联的灌溉命令ID';

-- 灌溉策略表
CREATE TABLE IF NOT EXISTS irrigation_strategies (
    id BIGSERIAL PRIMARY KEY,
    strategy_name VARCHAR(100) NOT NULL,
    strategy_type VARCHAR(30) NOT NULL,  -- MANUAL/RULE_BASED/EDGE_AI/WEATHER_AI/HYBRID_AI
    configuration JSONB NOT NULL,        -- 策略配置参数
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    priority INTEGER NOT NULL DEFAULT 5, -- 优先级 1-10，数字越小优先级越高
    applicable_device_types TEXT[],       -- 适用的设备类型数组
    applicable_crop_types TEXT[],         -- 适用的作物类型数组
    applicable_seasons TEXT[],            -- 适用的季节数组
    min_irrigation_interval_hours INTEGER, -- 最小灌溉间隔（小时）
    max_irrigation_duration_minutes INTEGER, -- 最大灌溉持续时间（分钟）
    soil_moisture_threshold_min DECIMAL(5,2), -- 土壤湿度阈值最小值
    soil_moisture_threshold_max DECIMAL(5,2), -- 土壤湿度阈值最大值
    temperature_threshold_min DECIMAL(5,2),   -- 温度阈值最小值
    temperature_threshold_max DECIMAL(5,2),   -- 温度阈值最大值
    humidity_threshold_min DECIMAL(5,2),      -- 湿度阈值最小值
    humidity_threshold_max DECIMAL(5,2),      -- 湿度阈值最大值
    ai_model_path VARCHAR(255),          -- AI模型文件路径
    ai_model_version VARCHAR(50),        -- AI模型版本
    ai_confidence_threshold DECIMAL(5,4), -- AI置信度阈值
    weather_api_config JSONB,            -- 天气API配置
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    usage_count BIGINT NOT NULL DEFAULT 0,
    success_count BIGINT NOT NULL DEFAULT 0,
    success_rate DECIMAL(5,4),           -- 成功率
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    version INTEGER NOT NULL DEFAULT 1,
    remarks TEXT,

    CONSTRAINT chk_strategy_type CHECK (strategy_type IN ('MANUAL','RULE_BASED','EDGE_AI','WEATHER_AI','HYBRID_AI')),
    CONSTRAINT chk_strategy_priority CHECK (priority >= 1 AND priority <= 10),
    CONSTRAINT chk_min_irrigation_interval CHECK (min_irrigation_interval_hours IS NULL OR min_irrigation_interval_hours > 0),
    CONSTRAINT chk_max_irrigation_duration CHECK (max_irrigation_duration_minutes IS NULL OR max_irrigation_duration_minutes > 0),
    CONSTRAINT chk_soil_moisture_thresholds CHECK (
        (soil_moisture_threshold_min IS NULL OR soil_moisture_threshold_min >= 0.00) AND
        (soil_moisture_threshold_max IS NULL OR soil_moisture_threshold_max <= 100.00) AND
        (soil_moisture_threshold_min IS NULL OR soil_moisture_threshold_max IS NULL OR 
         soil_moisture_threshold_min <= soil_moisture_threshold_max)
    ),
    CONSTRAINT chk_temperature_thresholds CHECK (
        (temperature_threshold_min IS NULL OR temperature_threshold_max IS NULL OR 
         temperature_threshold_min <= temperature_threshold_max)
    ),
    CONSTRAINT chk_humidity_thresholds CHECK (
        (humidity_threshold_min IS NULL OR humidity_threshold_min >= 0.00) AND
        (humidity_threshold_max IS NULL OR humidity_threshold_max <= 100.00) AND
        (humidity_threshold_min IS NULL OR humidity_threshold_max IS NULL OR 
         humidity_threshold_min <= humidity_threshold_max)
    ),
    CONSTRAINT chk_ai_confidence_threshold CHECK (ai_confidence_threshold IS NULL OR (ai_confidence_threshold >= 0.0000 AND ai_confidence_threshold <= 1.0000)),
    CONSTRAINT chk_success_rate CHECK (success_rate IS NULL OR (success_rate >= 0.0000 AND success_rate <= 1.0000)),
    CONSTRAINT chk_usage_count CHECK (usage_count >= 0),
    CONSTRAINT chk_success_count CHECK (success_count >= 0 AND success_count <= usage_count),
    CONSTRAINT chk_version CHECK (version > 0)
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_irrigation_strategies_strategy_type ON irrigation_strategies(strategy_type);
CREATE INDEX IF NOT EXISTS idx_irrigation_strategies_is_enabled ON irrigation_strategies(is_enabled);
CREATE INDEX IF NOT EXISTS idx_irrigation_strategies_priority ON irrigation_strategies(priority);
CREATE INDEX IF NOT EXISTS idx_irrigation_strategies_is_default ON irrigation_strategies(is_default);
CREATE INDEX IF NOT EXISTS idx_irrigation_strategies_success_rate ON irrigation_strategies(success_rate);
CREATE INDEX IF NOT EXISTS idx_irrigation_strategies_ai_model_version ON irrigation_strategies(ai_model_version);
CREATE INDEX IF NOT EXISTS idx_irrigation_strategies_created_at ON irrigation_strategies(created_at);

-- 创建灌溉策略表的更新时间触发器
DROP TRIGGER IF EXISTS update_irrigation_strategies_updated_at ON irrigation_strategies;
CREATE TRIGGER update_irrigation_strategies_updated_at
    BEFORE UPDATE ON irrigation_strategies
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- 添加表和字段注释
COMMENT ON TABLE irrigation_strategies IS '灌溉策略表';
COMMENT ON COLUMN irrigation_strategies.id IS '策略ID';
COMMENT ON COLUMN irrigation_strategies.strategy_name IS '策略名称';
COMMENT ON COLUMN irrigation_strategies.strategy_type IS '策略类型';
COMMENT ON COLUMN irrigation_strategies.configuration IS '策略配置参数（JSON格式）';
COMMENT ON COLUMN irrigation_strategies.is_enabled IS '是否启用';
COMMENT ON COLUMN irrigation_strategies.priority IS '优先级（1-10）';
COMMENT ON COLUMN irrigation_strategies.applicable_device_types IS '适用的设备类型';
COMMENT ON COLUMN irrigation_strategies.applicable_crop_types IS '适用的作物类型';
COMMENT ON COLUMN irrigation_strategies.applicable_seasons IS '适用的季节';
COMMENT ON COLUMN irrigation_strategies.ai_model_path IS 'AI模型文件路径';
COMMENT ON COLUMN irrigation_strategies.ai_model_version IS 'AI模型版本';
COMMENT ON COLUMN irrigation_strategies.ai_confidence_threshold IS 'AI置信度阈值';
COMMENT ON COLUMN irrigation_strategies.weather_api_config IS '天气API配置（JSON格式）';
COMMENT ON COLUMN irrigation_strategies.usage_count IS '使用次数';
COMMENT ON COLUMN irrigation_strategies.success_count IS '成功次数';
COMMENT ON COLUMN irrigation_strategies.success_rate IS '成功率';
COMMENT ON COLUMN irrigation_strategies.is_default IS '是否为默认策略';
COMMENT ON COLUMN irrigation_strategies.version IS '策略版本号';