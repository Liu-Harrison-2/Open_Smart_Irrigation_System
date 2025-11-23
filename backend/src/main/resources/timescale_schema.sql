-- TimescaleDB时序数据库表结构
-- 用于存储高频时序数据，支持时间分区和数据压缩

-- ========================================
-- 设备心跳记录表（时序表）
-- ========================================
CREATE TABLE IF NOT EXISTS device_heartbeats (
    id BIGSERIAL NOT NULL,
    device_id BIGINT NOT NULL,
    heartbeat_time TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status TEXT,
    rssi INT,
    voltage DECIMAL(6,2),
    payload JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 迁移兼容：移除不包含分区时间列的唯一/主键约束（老表改造）
DO $$
DECLARE r RECORD;
BEGIN
  FOR r IN
    SELECT conname
    FROM pg_constraint con
    JOIN pg_class rel ON rel.oid = con.conrelid
    JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
    WHERE nsp.nspname = current_schema()
      AND rel.relname = 'device_heartbeats'
      AND con.contype IN ('p','u')
      AND NOT EXISTS (
        SELECT 1
        FROM pg_attribute att
        WHERE att.attrelid = rel.oid
          AND att.attnum = ANY (con.conkey)
          AND att.attname = 'heartbeat_time'
      )
  LOOP
    EXECUTE format('ALTER TABLE device_heartbeats DROP CONSTRAINT %I', r.conname);
  END LOOP;
END $$ LANGUAGE plpgsql;

-- 迁移兼容：移除不包含分区时间列的唯一索引（老表改造）
DO $$
DECLARE idx RECORD;
BEGIN
  FOR idx IN
    SELECT c.relname AS idx_name
    FROM pg_class t
    JOIN pg_namespace ns ON ns.oid = t.relnamespace
    JOIN pg_index i ON i.indrelid = t.oid
    JOIN pg_class c ON c.oid = i.indexrelid
    WHERE ns.nspname = current_schema()
      AND t.relname = 'device_heartbeats'
      AND i.indisunique = TRUE
      AND NOT EXISTS (
        SELECT 1
        FROM pg_attribute a
        WHERE a.attrelid = t.oid
          AND a.attnum = ANY (i.indkey)
          AND a.attname = 'heartbeat_time'
      )
  LOOP
    EXECUTE format('DROP INDEX IF EXISTS %I', idx.idx_name);
  END LOOP;
END $$ LANGUAGE plpgsql;

-- 创建TimescaleDB hypertable（以heartbeat_time为时间列）
SELECT create_hypertable('device_heartbeats', 'heartbeat_time', 
    chunk_time_interval => INTERVAL '1 day',
    if_not_exists => TRUE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_device_heartbeats_id ON device_heartbeats(id);
CREATE INDEX IF NOT EXISTS idx_heartbeats_time ON device_heartbeats(heartbeat_time DESC);
CREATE INDEX IF NOT EXISTS idx_heartbeats_device_id ON device_heartbeats(device_id, heartbeat_time DESC);
CREATE INDEX IF NOT EXISTS idx_heartbeats_status ON device_heartbeats(status, heartbeat_time DESC);

-- 添加表和字段注释
COMMENT ON TABLE device_heartbeats IS '设备心跳记录表（TimescaleDB时序表）';
COMMENT ON COLUMN device_heartbeats.id IS '心跳记录ID';
COMMENT ON COLUMN device_heartbeats.device_id IS '设备ID（外键关联PostgreSQL devices表）';
COMMENT ON COLUMN device_heartbeats.heartbeat_time IS '心跳时间（时序主键）';
COMMENT ON COLUMN device_heartbeats.status IS '设备状态';
COMMENT ON COLUMN device_heartbeats.rssi IS '信号强度';
COMMENT ON COLUMN device_heartbeats.voltage IS '设备电压';
COMMENT ON COLUMN device_heartbeats.payload IS '设备端上报的原始数据';
COMMENT ON COLUMN device_heartbeats.created_at IS '记录创建时间';

-- ========================================
-- 传感器数据表（时序表）
-- ========================================
CREATE TABLE IF NOT EXISTS sensor_data (
    id BIGSERIAL NOT NULL,
    device_id BIGINT NOT NULL,
    sensor_type TEXT NOT NULL,    -- TEMPERATURE/HUMIDITY/SOIL_MOISTURE/PH/EC/LIGHT/CO2...
    value DECIMAL(10,4) NOT NULL,
    unit TEXT,                    -- 单位（°C, %, ppm, lux等）
    zone_name TEXT,               -- 业务分区名称
    collected_at TIMESTAMPTZ NOT NULL,   -- 数据采集时间
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    raw_data JSONB,                      -- 原始数据（可选）
    
    CONSTRAINT chk_sensor_type CHECK (sensor_type IN ('TEMPERATURE','HUMIDITY','SOIL_MOISTURE','PH','EC','LIGHT','CO2','PRESSURE','WIND_SPEED','RAINFALL'))
);

-- 迁移兼容：移除不包含分区时间列的唯一/主键约束（老表改造）
DO $$
DECLARE r RECORD;
BEGIN
  FOR r IN
    SELECT conname
    FROM pg_constraint con
    JOIN pg_class rel ON rel.oid = con.conrelid
    JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
    WHERE nsp.nspname = current_schema()
      AND rel.relname = 'sensor_data'
      AND con.contype IN ('p','u')
      AND NOT EXISTS (
        SELECT 1
        FROM pg_attribute att
        WHERE att.attrelid = rel.oid
          AND att.attnum = ANY (con.conkey)
          AND att.attname = 'collected_at'
      )
  LOOP
    EXECUTE format('ALTER TABLE sensor_data DROP CONSTRAINT %I', r.conname);
  END LOOP;
END $$ LANGUAGE plpgsql;

-- 迁移兼容：移除不包含分区时间列的唯一索引（老表改造）
DO $$
DECLARE idx RECORD;
BEGIN
  FOR idx IN
    SELECT c.relname AS idx_name
    FROM pg_class t
    JOIN pg_namespace ns ON ns.oid = t.relnamespace
    JOIN pg_index i ON i.indrelid = t.oid
    JOIN pg_class c ON c.oid = i.indexrelid
    WHERE ns.nspname = current_schema()
      AND t.relname = 'sensor_data'
      AND i.indisunique = TRUE
      AND NOT EXISTS (
        SELECT 1
        FROM pg_attribute a
        WHERE a.attrelid = t.oid
          AND a.attnum = ANY (i.indkey)
          AND a.attname = 'collected_at'
      )
  LOOP
    EXECUTE format('DROP INDEX IF EXISTS %I', idx.idx_name);
  END LOOP;
END $$ LANGUAGE plpgsql;

-- 创建TimescaleDB hypertable（以collected_at为时间列）
SELECT create_hypertable('sensor_data', 'collected_at', 
    chunk_time_interval => INTERVAL '1 day',
    if_not_exists => TRUE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_sensor_data_id ON sensor_data(id);
CREATE INDEX IF NOT EXISTS idx_sensor_data_collected_at ON sensor_data(collected_at DESC);
CREATE INDEX IF NOT EXISTS idx_sensor_data_device_id ON sensor_data(device_id, collected_at DESC);
CREATE INDEX IF NOT EXISTS idx_sensor_data_type ON sensor_data(sensor_type, collected_at DESC);
CREATE INDEX IF NOT EXISTS idx_sensor_data_zone ON sensor_data(zone_name, collected_at DESC);
CREATE INDEX IF NOT EXISTS idx_sensor_data_device_type_time ON sensor_data(device_id, sensor_type, collected_at DESC);

-- 添加表和字段注释
COMMENT ON TABLE sensor_data IS '传感器数据表（TimescaleDB时序表）';
COMMENT ON COLUMN sensor_data.id IS '数据ID';
COMMENT ON COLUMN sensor_data.device_id IS '设备ID（外键关联PostgreSQL devices表）';
COMMENT ON COLUMN sensor_data.sensor_type IS '传感器类型';
COMMENT ON COLUMN sensor_data.value IS '传感器数值';
COMMENT ON COLUMN sensor_data.unit IS '数值单位';
COMMENT ON COLUMN sensor_data.zone_name IS '业务分区名称';
COMMENT ON COLUMN sensor_data.collected_at IS '数据采集时间（时序主键）';
COMMENT ON COLUMN sensor_data.created_at IS '记录创建时间';
COMMENT ON COLUMN sensor_data.raw_data IS '原始数据（JSON格式）';

-- ========================================
-- 灌溉记录表（时序表）
-- ========================================
CREATE TABLE IF NOT EXISTS irrigation_records (
    id BIGSERIAL NOT NULL,
    device_id BIGINT NOT NULL,
    zone_name TEXT NOT NULL,     -- 灌溉分区名称
    irrigation_type TEXT NOT NULL, -- MANUAL/AUTO/SCHEDULED/EMERGENCY
    start_time TIMESTAMPTZ NOT NULL,     -- 灌溉开始时间
    end_time TIMESTAMPTZ,                -- 灌溉结束时间
    duration_minutes INT,                -- 灌溉持续时间（分钟）
    water_volume_liters DECIMAL(10,2),   -- 用水量（升）
    flow_rate DECIMAL(8,2),              -- 流量（L/min）
    pressure DECIMAL(6,2),               -- 压力（bar）
    status TEXT NOT NULL DEFAULT 'RUNNING', -- RUNNING/COMPLETED/STOPPED/FAILED
    triggered_by BIGINT,                 -- 触发用户ID（手动操作时）
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    remark TEXT,                         -- 备注信息
    
    CONSTRAINT chk_irrigation_type CHECK (irrigation_type IN ('MANUAL','AUTO','SCHEDULED','EMERGENCY')),
    CONSTRAINT chk_irrigation_status CHECK (status IN ('RUNNING','COMPLETED','STOPPED','FAILED')),
    CONSTRAINT chk_duration_positive CHECK (duration_minutes IS NULL OR duration_minutes > 0),
    CONSTRAINT chk_water_volume_positive CHECK (water_volume_liters IS NULL OR water_volume_liters >= 0),
    CONSTRAINT chk_flow_rate_positive CHECK (flow_rate IS NULL OR flow_rate > 0),
    CONSTRAINT chk_pressure_positive CHECK (pressure IS NULL OR pressure >= 0)
);

-- 迁移兼容：移除不包含分区时间列的唯一/主键约束（老表改造）
DO $$
DECLARE r RECORD;
BEGIN
  FOR r IN
    SELECT conname
    FROM pg_constraint con
    JOIN pg_class rel ON rel.oid = con.conrelid
    JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
    WHERE nsp.nspname = current_schema()
      AND rel.relname = 'irrigation_records'
      AND con.contype IN ('p','u')
      AND NOT EXISTS (
        SELECT 1
        FROM pg_attribute att
        WHERE att.attrelid = rel.oid
          AND att.attnum = ANY (con.conkey)
          AND att.attname = 'start_time'
      )
  LOOP
    EXECUTE format('ALTER TABLE irrigation_records DROP CONSTRAINT %I', r.conname);
  END LOOP;
END $$ LANGUAGE plpgsql;

-- 迁移兼容：移除不包含分区时间列的唯一索引（老表改造）
DO $$
DECLARE idx RECORD;
BEGIN
  FOR idx IN
    SELECT c.relname AS idx_name
    FROM pg_class t
    JOIN pg_namespace ns ON ns.oid = t.relnamespace
    JOIN pg_index i ON i.indrelid = t.oid
    JOIN pg_class c ON c.oid = i.indexrelid
    WHERE ns.nspname = current_schema()
      AND t.relname = 'irrigation_records'
      AND i.indisunique = TRUE
      AND NOT EXISTS (
        SELECT 1
        FROM pg_attribute a
        WHERE a.attrelid = t.oid
          AND a.attnum = ANY (i.indkey)
          AND a.attname = 'start_time'
      )
  LOOP
    EXECUTE format('DROP INDEX IF EXISTS %I', idx.idx_name);
  END LOOP;
END $$ LANGUAGE plpgsql;

-- 创建TimescaleDB hypertable（以start_time为时间列）
SELECT create_hypertable('irrigation_records', 'start_time', 
    chunk_time_interval => INTERVAL '1 day',
    if_not_exists => TRUE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_irrigation_records_id ON irrigation_records(id);
CREATE INDEX IF NOT EXISTS idx_irrigation_records_start_time ON irrigation_records(start_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_records_device_id ON irrigation_records(device_id, start_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_records_zone ON irrigation_records(zone_name, start_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_records_status ON irrigation_records(status, start_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_records_type ON irrigation_records(irrigation_type, start_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_records_triggered_by ON irrigation_records(triggered_by, start_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_records_device_zone_time ON irrigation_records(device_id, zone_name, start_time DESC);

-- 添加表和字段注释
COMMENT ON TABLE irrigation_records IS '灌溉记录表（TimescaleDB时序表）';
COMMENT ON COLUMN irrigation_records.id IS '记录ID';
COMMENT ON COLUMN irrigation_records.device_id IS '设备ID（外键关联PostgreSQL devices表）';
COMMENT ON COLUMN irrigation_records.zone_name IS '灌溉分区名称';
COMMENT ON COLUMN irrigation_records.irrigation_type IS '灌溉类型';
COMMENT ON COLUMN irrigation_records.start_time IS '灌溉开始时间（时序主键）';
COMMENT ON COLUMN irrigation_records.end_time IS '灌溉结束时间';
COMMENT ON COLUMN irrigation_records.duration_minutes IS '灌溉持续时间（分钟）';
COMMENT ON COLUMN irrigation_records.water_volume_liters IS '用水量（升）';
COMMENT ON COLUMN irrigation_records.flow_rate IS '流量（L/min）';
COMMENT ON COLUMN irrigation_records.pressure IS '压力（bar）';
COMMENT ON COLUMN irrigation_records.status IS '灌溉状态';
COMMENT ON COLUMN irrigation_records.triggered_by IS '触发用户ID（外键关联PostgreSQL users表）';
COMMENT ON COLUMN irrigation_records.created_at IS '记录创建时间';
COMMENT ON COLUMN irrigation_records.remark IS '备注信息';

-- ========================================
-- TimescaleDB优化配置
-- ========================================

-- 启用压缩（幂等）
ALTER TABLE device_heartbeats SET (timescaledb.compress);
ALTER TABLE sensor_data SET (timescaledb.compress);
ALTER TABLE irrigation_records SET (timescaledb.compress);

-- 1. 数据压缩策略（7天后压缩数据，幂等）
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'device_heartbeats' AND proc_name = 'policy_compression'
  ) THEN
    PERFORM add_compression_policy('device_heartbeats', INTERVAL '7 days');
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'sensor_data' AND proc_name = 'policy_compression'
  ) THEN
    PERFORM add_compression_policy('sensor_data', INTERVAL '7 days');
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'irrigation_records' AND proc_name = 'policy_compression'
  ) THEN
    PERFORM add_compression_policy('irrigation_records', INTERVAL '7 days');
  END IF;
END $$ LANGUAGE plpgsql;

-- 2. 数据保留策略（保留1年数据，幂等）
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'device_heartbeats' AND proc_name = 'policy_retention'
  ) THEN
    PERFORM add_retention_policy('device_heartbeats', INTERVAL '1 year');
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'sensor_data' AND proc_name = 'policy_retention'
  ) THEN
    PERFORM add_retention_policy('sensor_data', INTERVAL '1 year');
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'irrigation_records' AND proc_name = 'policy_retention'
  ) THEN
    PERFORM add_retention_policy('irrigation_records', INTERVAL '1 year');
  END IF;
END $$ LANGUAGE plpgsql;

-- 3. 连续聚合视图（用于快速查询统计数据）

-- 每小时传感器数据聚合
CREATE MATERIALIZED VIEW IF NOT EXISTS sensor_data_hourly
WITH (timescaledb.continuous) AS
SELECT 
    time_bucket('1 hour', collected_at) AS bucket,
    device_id,
    sensor_type,
    zone_name,
    AVG(value) AS avg_value,
    MIN(value) AS min_value,
    MAX(value) AS max_value,
    COUNT(*) AS sample_count
FROM sensor_data
GROUP BY bucket, device_id, sensor_type, zone_name;

-- 添加连续聚合刷新策略（幂等）
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'sensor_data_hourly' AND proc_name = 'policy_refresh_continuous_aggregate'
  ) THEN
    PERFORM add_continuous_aggregate_policy('sensor_data_hourly',
      start_offset => INTERVAL '1 day',
      end_offset => INTERVAL '1 hour',
      schedule_interval => INTERVAL '1 hour');
  END IF;
END $$ LANGUAGE plpgsql;

-- 每日灌溉统计聚合
CREATE MATERIALIZED VIEW IF NOT EXISTS irrigation_daily_stats
WITH (timescaledb.continuous) AS
SELECT 
    time_bucket('1 day', start_time) AS bucket,
    device_id,
    zone_name,
    irrigation_type,
    COUNT(*) AS irrigation_count,
    SUM(duration_minutes) AS total_duration_minutes,
    SUM(water_volume_liters) AS total_water_volume_liters,
    AVG(flow_rate) AS avg_flow_rate,
    AVG(pressure) AS avg_pressure
FROM irrigation_records
WHERE status = 'COMPLETED'
GROUP BY bucket, device_id, zone_name, irrigation_type;

-- 添加连续聚合刷新策略（幂等）
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'irrigation_daily_stats' AND proc_name = 'policy_refresh_continuous_aggregate'
  ) THEN
    PERFORM add_continuous_aggregate_policy('irrigation_daily_stats',
      start_offset => INTERVAL '7 days',
      end_offset => INTERVAL '1 day',
      schedule_interval => INTERVAL '1 hour');
  END IF;
END $$ LANGUAGE plpgsql;

-- 4. 创建有用的函数

-- 获取设备最新心跳状态
CREATE OR REPLACE FUNCTION get_latest_device_heartbeat(device_id_param BIGINT)
RETURNS TABLE(
    device_id BIGINT,
    heartbeat_time TIMESTAMPTZ,
    status TEXT,
    rssi INT,
    voltage DECIMAL(6,2)
) AS $$
BEGIN
    RETURN QUERY
    SELECT 
        dh.device_id,
        dh.heartbeat_time,
        dh.status,
        dh.rssi,
        dh.voltage
    FROM device_heartbeats dh
    WHERE dh.device_id = device_id_param
    ORDER BY dh.heartbeat_time DESC
    LIMIT 1;
END;
$$ LANGUAGE plpgsql;

-- 获取传感器最新数据
CREATE OR REPLACE FUNCTION get_latest_sensor_data(device_id_param BIGINT, sensor_type_param TEXT)
RETURNS TABLE(
    device_id BIGINT,
    sensor_type TEXT,
    value DECIMAL(10,4),
    unit TEXT,
    collected_at TIMESTAMPTZ
) AS $$
BEGIN
    RETURN QUERY
    SELECT 
        sd.device_id,
        sd.sensor_type,
        sd.value,
        sd.unit,
        sd.collected_at
    FROM sensor_data sd
    WHERE sd.device_id = device_id_param 
      AND sd.sensor_type = sensor_type_param
    ORDER BY sd.collected_at DESC
    LIMIT 1;
END;
$$ LANGUAGE plpgsql;

-- 添加函数注释
COMMENT ON FUNCTION get_latest_device_heartbeat(BIGINT) IS '获取指定设备的最新心跳状态';
COMMENT ON FUNCTION get_latest_sensor_data(BIGINT, TEXT) IS '获取指定设备和传感器类型的最新数据';

-- ========================================
-- 灌溉控制模块时序数据表结构
-- ========================================

-- AI决策执行记录表（时序表）
CREATE TABLE IF NOT EXISTS ai_decision_execution_records (
    id BIGSERIAL NOT NULL,
    device_id BIGINT NOT NULL,
    device_uid VARCHAR(64) NOT NULL,
    decision_id BIGINT NOT NULL,           -- 关联ai_decision_logs表的ID
    execution_time TIMESTAMPTZ NOT NULL,   -- 执行时间（时序主键）
    execution_type VARCHAR(30) NOT NULL,   -- EDGE_AI/WEATHER_AI/HYBRID_AI/RULE_BASED
    input_sensor_data JSONB,               -- 输入的传感器数据快照
    weather_conditions JSONB,              -- 天气条件快照
    decision_parameters JSONB,             -- 决策参数
    recommended_action VARCHAR(50),        -- 推荐动作
    actual_action VARCHAR(50),             -- 实际执行动作
    execution_result VARCHAR(20),          -- 执行结果 SUCCESS/FAILED/PARTIAL
    confidence_score DECIMAL(5,4),         -- 置信度分数
    processing_time_ms INTEGER,            -- 处理时间（毫秒）
    irrigation_duration_seconds INTEGER,   -- 灌溉持续时间（秒）
    water_flow_rate DECIMAL(8,2),         -- 水流量（L/min）
    soil_moisture_before DECIMAL(5,2),     -- 执行前土壤湿度
    soil_moisture_after DECIMAL(5,2),      -- 执行后土壤湿度
    energy_consumption DECIMAL(8,2),       -- 能耗（kWh）
    cost_estimation DECIMAL(10,2),         -- 成本估算
    effectiveness_score DECIMAL(5,4),      -- 效果评分（0-1）
    user_feedback VARCHAR(20),             -- 用户反馈
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    remarks TEXT,

    CONSTRAINT chk_ai_execution_type CHECK (execution_type IN ('EDGE_AI','WEATHER_AI','HYBRID_AI','RULE_BASED')),
    CONSTRAINT chk_ai_execution_result CHECK (execution_result IN ('SUCCESS','FAILED','PARTIAL')),
    CONSTRAINT chk_ai_confidence_score CHECK (confidence_score IS NULL OR (confidence_score >= 0.0000 AND confidence_score <= 1.0000)),
    CONSTRAINT chk_ai_effectiveness_score CHECK (effectiveness_score IS NULL OR (effectiveness_score >= 0.0000 AND effectiveness_score <= 1.0000)),
    CONSTRAINT chk_ai_processing_time CHECK (processing_time_ms IS NULL OR processing_time_ms >= 0),
    CONSTRAINT chk_ai_irrigation_duration CHECK (irrigation_duration_seconds IS NULL OR irrigation_duration_seconds > 0),
    CONSTRAINT chk_ai_water_flow_rate CHECK (water_flow_rate IS NULL OR water_flow_rate > 0),
    CONSTRAINT chk_ai_soil_moisture_before CHECK (soil_moisture_before IS NULL OR (soil_moisture_before >= 0.00 AND soil_moisture_before <= 100.00)),
    CONSTRAINT chk_ai_soil_moisture_after CHECK (soil_moisture_after IS NULL OR (soil_moisture_after >= 0.00 AND soil_moisture_after <= 100.00)),
    CONSTRAINT chk_ai_energy_consumption CHECK (energy_consumption IS NULL OR energy_consumption >= 0),
    CONSTRAINT chk_ai_cost_estimation CHECK (cost_estimation IS NULL OR cost_estimation >= 0),
    CONSTRAINT chk_ai_user_feedback CHECK (user_feedback IS NULL OR user_feedback IN ('POSITIVE','NEGATIVE','NEUTRAL'))
);

-- 创建TimescaleDB hypertable（以execution_time为时间列）
SELECT create_hypertable('ai_decision_execution_records', 'execution_time', 
    chunk_time_interval => INTERVAL '1 day',
    if_not_exists => TRUE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_id ON ai_decision_execution_records(id);
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_execution_time ON ai_decision_execution_records(execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_device_id ON ai_decision_execution_records(device_id, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_device_uid ON ai_decision_execution_records(device_uid, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_decision_id ON ai_decision_execution_records(decision_id, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_execution_type ON ai_decision_execution_records(execution_type, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_execution_result ON ai_decision_execution_records(execution_result, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_confidence_score ON ai_decision_execution_records(confidence_score, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_ai_execution_records_effectiveness_score ON ai_decision_execution_records(effectiveness_score, execution_time DESC);

-- 添加表和字段注释
COMMENT ON TABLE ai_decision_execution_records IS 'AI决策执行记录表（TimescaleDB时序表）';
COMMENT ON COLUMN ai_decision_execution_records.id IS '记录ID';
COMMENT ON COLUMN ai_decision_execution_records.device_id IS '设备ID';
COMMENT ON COLUMN ai_decision_execution_records.device_uid IS '设备唯一标识';
COMMENT ON COLUMN ai_decision_execution_records.decision_id IS '关联的AI决策日志ID';
COMMENT ON COLUMN ai_decision_execution_records.execution_time IS '执行时间（时序主键）';
COMMENT ON COLUMN ai_decision_execution_records.execution_type IS 'AI执行类型';
COMMENT ON COLUMN ai_decision_execution_records.input_sensor_data IS '输入传感器数据快照（JSON格式）';
COMMENT ON COLUMN ai_decision_execution_records.weather_conditions IS '天气条件快照（JSON格式）';
COMMENT ON COLUMN ai_decision_execution_records.decision_parameters IS '决策参数（JSON格式）';
COMMENT ON COLUMN ai_decision_execution_records.recommended_action IS '推荐动作';
COMMENT ON COLUMN ai_decision_execution_records.actual_action IS '实际执行动作';
COMMENT ON COLUMN ai_decision_execution_records.execution_result IS '执行结果';
COMMENT ON COLUMN ai_decision_execution_records.confidence_score IS '置信度分数';
COMMENT ON COLUMN ai_decision_execution_records.processing_time_ms IS '处理时间（毫秒）';
COMMENT ON COLUMN ai_decision_execution_records.irrigation_duration_seconds IS '灌溉持续时间（秒）';
COMMENT ON COLUMN ai_decision_execution_records.water_flow_rate IS '水流量（L/min）';
COMMENT ON COLUMN ai_decision_execution_records.soil_moisture_before IS '执行前土壤湿度（百分比）';
COMMENT ON COLUMN ai_decision_execution_records.soil_moisture_after IS '执行后土壤湿度（百分比）';
COMMENT ON COLUMN ai_decision_execution_records.energy_consumption IS '能耗（kWh）';
COMMENT ON COLUMN ai_decision_execution_records.cost_estimation IS '成本估算';
COMMENT ON COLUMN ai_decision_execution_records.effectiveness_score IS '效果评分（0-1）';
COMMENT ON COLUMN ai_decision_execution_records.user_feedback IS '用户反馈';

-- 灌溉命令执行记录表（时序表）
CREATE TABLE IF NOT EXISTS irrigation_command_execution_records (
    id BIGSERIAL NOT NULL,
    command_id BIGINT NOT NULL,            -- 关联irrigation_commands表的ID
    device_id BIGINT NOT NULL,
    device_uid VARCHAR(64) NOT NULL,
    execution_time TIMESTAMPTZ NOT NULL,   -- 执行时间（时序主键）
    command_type VARCHAR(50) NOT NULL,     -- START_IRRIGATION/STOP_IRRIGATION/EMERGENCY_STOP等
    execution_stage VARCHAR(30) NOT NULL,  -- SENT/ACKNOWLEDGED/EXECUTING/COMPLETED/FAILED
    stage_timestamp TIMESTAMPTZ NOT NULL,  -- 阶段时间戳
    response_time_ms INTEGER,              -- 响应时间（毫秒）
    mqtt_message_id VARCHAR(100),          -- MQTT消息ID
    device_response JSONB,                 -- 设备响应数据
    error_code VARCHAR(50),                -- 错误代码
    error_message TEXT,                    -- 错误信息
    retry_attempt INTEGER DEFAULT 0,       -- 重试次数
    network_latency_ms INTEGER,            -- 网络延迟（毫秒）
    signal_strength INTEGER,               -- 信号强度
    battery_level DECIMAL(5,2),            -- 电池电量（百分比）
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    remarks TEXT,

    CONSTRAINT chk_irrigation_command_type CHECK (command_type IN ('START_IRRIGATION','STOP_IRRIGATION','EMERGENCY_STOP','SET_SCHEDULE','UPDATE_CONFIG')),
    CONSTRAINT chk_irrigation_execution_stage CHECK (execution_stage IN ('SENT','ACKNOWLEDGED','EXECUTING','COMPLETED','FAILED','TIMEOUT')),
    CONSTRAINT chk_irrigation_response_time CHECK (response_time_ms IS NULL OR response_time_ms >= 0),
    CONSTRAINT chk_irrigation_retry_attempt CHECK (retry_attempt >= 0),
    CONSTRAINT chk_irrigation_network_latency CHECK (network_latency_ms IS NULL OR network_latency_ms >= 0),
    CONSTRAINT chk_irrigation_battery_level CHECK (battery_level IS NULL OR (battery_level >= 0.00 AND battery_level <= 100.00))
);

-- 创建TimescaleDB hypertable（以execution_time为时间列）
SELECT create_hypertable('irrigation_command_execution_records', 'execution_time', 
    chunk_time_interval => INTERVAL '1 day',
    if_not_exists => TRUE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_irrigation_command_execution_records_id ON irrigation_command_execution_records(id);
CREATE INDEX IF NOT EXISTS idx_irrigation_command_execution_records_execution_time ON irrigation_command_execution_records(execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_command_execution_records_command_id ON irrigation_command_execution_records(command_id, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_command_execution_records_device_id ON irrigation_command_execution_records(device_id, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_command_execution_records_device_uid ON irrigation_command_execution_records(device_uid, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_command_execution_records_command_type ON irrigation_command_execution_records(command_type, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_command_execution_records_execution_stage ON irrigation_command_execution_records(execution_stage, execution_time DESC);
CREATE INDEX IF NOT EXISTS idx_irrigation_command_execution_records_mqtt_message_id ON irrigation_command_execution_records(mqtt_message_id, execution_time DESC);

-- 添加表和字段注释
COMMENT ON TABLE irrigation_command_execution_records IS '灌溉命令执行记录表（TimescaleDB时序表）';
COMMENT ON COLUMN irrigation_command_execution_records.id IS '记录ID';
COMMENT ON COLUMN irrigation_command_execution_records.command_id IS '关联的灌溉命令ID';
COMMENT ON COLUMN irrigation_command_execution_records.device_id IS '设备ID';
COMMENT ON COLUMN irrigation_command_execution_records.device_uid IS '设备唯一标识';
COMMENT ON COLUMN irrigation_command_execution_records.execution_time IS '执行时间（时序主键）';
COMMENT ON COLUMN irrigation_command_execution_records.command_type IS '命令类型';
COMMENT ON COLUMN irrigation_command_execution_records.execution_stage IS '执行阶段';
COMMENT ON COLUMN irrigation_command_execution_records.stage_timestamp IS '阶段时间戳';
COMMENT ON COLUMN irrigation_command_execution_records.response_time_ms IS '响应时间（毫秒）';
COMMENT ON COLUMN irrigation_command_execution_records.mqtt_message_id IS 'MQTT消息ID';
COMMENT ON COLUMN irrigation_command_execution_records.device_response IS '设备响应数据（JSON格式）';
COMMENT ON COLUMN irrigation_command_execution_records.error_code IS '错误代码';
COMMENT ON COLUMN irrigation_command_execution_records.error_message IS '错误信息';
COMMENT ON COLUMN irrigation_command_execution_records.retry_attempt IS '重试次数';
COMMENT ON COLUMN irrigation_command_execution_records.network_latency_ms IS '网络延迟（毫秒）';
COMMENT ON COLUMN irrigation_command_execution_records.signal_strength IS '信号强度';
COMMENT ON COLUMN irrigation_command_execution_records.battery_level IS '电池电量（百分比）';

-- ========================================
-- 灌溉控制模块时序数据优化配置
-- ========================================

-- 启用压缩（幂等）
ALTER TABLE ai_decision_execution_records SET (timescaledb.compress);
ALTER TABLE irrigation_command_execution_records SET (timescaledb.compress);

-- 数据压缩策略（7天后压缩数据，幂等）
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'ai_decision_execution_records' AND proc_name = 'policy_compression'
  ) THEN
    PERFORM add_compression_policy('ai_decision_execution_records', INTERVAL '7 days');
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'irrigation_command_execution_records' AND proc_name = 'policy_compression'
  ) THEN
    PERFORM add_compression_policy('irrigation_command_execution_records', INTERVAL '7 days');
  END IF;
END $$ LANGUAGE plpgsql;

-- 数据保留策略（保留1年数据，幂等）
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'ai_decision_execution_records' AND proc_name = 'policy_retention'
  ) THEN
    PERFORM add_retention_policy('ai_decision_execution_records', INTERVAL '1 year');
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'irrigation_command_execution_records' AND proc_name = 'policy_retention'
  ) THEN
    PERFORM add_retention_policy('irrigation_command_execution_records', INTERVAL '1 year');
  END IF;
END $$ LANGUAGE plpgsql;

-- 连续聚合视图：AI决策效果统计
CREATE MATERIALIZED VIEW IF NOT EXISTS ai_decision_effectiveness_hourly
WITH (timescaledb.continuous) AS
SELECT 
    time_bucket('1 hour', execution_time) AS bucket,
    device_id,
    execution_type,
    COUNT(*) AS total_executions,
    COUNT(CASE WHEN execution_result = 'SUCCESS' THEN 1 END) AS successful_executions,
    AVG(confidence_score) AS avg_confidence_score,
    AVG(effectiveness_score) AS avg_effectiveness_score,
    AVG(processing_time_ms) AS avg_processing_time_ms,
    SUM(irrigation_duration_seconds) AS total_irrigation_duration_seconds,
    AVG(water_flow_rate) AS avg_water_flow_rate,
    SUM(energy_consumption) AS total_energy_consumption,
    SUM(cost_estimation) AS total_cost_estimation
FROM ai_decision_execution_records
GROUP BY bucket, device_id, execution_type;

-- 添加连续聚合刷新策略（幂等）
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'ai_decision_effectiveness_hourly' AND proc_name = 'policy_refresh_continuous_aggregate'
  ) THEN
    PERFORM add_continuous_aggregate_policy('ai_decision_effectiveness_hourly',
      start_offset => INTERVAL '1 day',
      end_offset => INTERVAL '1 hour',
      schedule_interval => INTERVAL '1 hour');
  END IF;
END $$ LANGUAGE plpgsql;

-- 连续聚合视图：灌溉命令执行统计
CREATE MATERIALIZED VIEW IF NOT EXISTS irrigation_command_performance_hourly
WITH (timescaledb.continuous) AS
SELECT 
    time_bucket('1 hour', execution_time) AS bucket,
    device_id,
    command_type,
    execution_stage,
    COUNT(*) AS total_commands,
    AVG(response_time_ms) AS avg_response_time_ms,
    AVG(network_latency_ms) AS avg_network_latency_ms,
    AVG(signal_strength) AS avg_signal_strength,
    AVG(battery_level) AS avg_battery_level,
    COUNT(CASE WHEN execution_stage = 'COMPLETED' THEN 1 END) AS completed_commands,
    COUNT(CASE WHEN execution_stage = 'FAILED' THEN 1 END) AS failed_commands,
    SUM(retry_attempt) AS total_retry_attempts
FROM irrigation_command_execution_records
GROUP BY bucket, device_id, command_type, execution_stage;

-- 添加连续聚合刷新策略（幂等）
DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM timescaledb_information.jobs
    WHERE hypertable_name = 'irrigation_command_performance_hourly' AND proc_name = 'policy_refresh_continuous_aggregate'
  ) THEN
    PERFORM add_continuous_aggregate_policy('irrigation_command_performance_hourly',
      start_offset => INTERVAL '1 day',
      end_offset => INTERVAL '1 hour',
      schedule_interval => INTERVAL '1 hour');
  END IF;
END $$ LANGUAGE plpgsql;

-- ========================================
-- 灌溉控制模块专用函数
-- ========================================

-- 获取设备最新AI决策执行记录
CREATE OR REPLACE FUNCTION get_latest_ai_decision_execution(device_id_param BIGINT)
RETURNS TABLE(
    device_id BIGINT,
    execution_time TIMESTAMPTZ,
    execution_type VARCHAR(30),
    execution_result VARCHAR(20),
    confidence_score DECIMAL(5,4),
    effectiveness_score DECIMAL(5,4),
    irrigation_duration_seconds INTEGER
) AS $$
BEGIN
    RETURN QUERY
    SELECT 
        aer.device_id,
        aer.execution_time,
        aer.execution_type,
        aer.execution_result,
        aer.confidence_score,
        aer.effectiveness_score,
        aer.irrigation_duration_seconds
    FROM ai_decision_execution_records aer
    WHERE aer.device_id = device_id_param
    ORDER BY aer.execution_time DESC
    LIMIT 1;
END;
$$ LANGUAGE plpgsql;

-- 获取设备最新灌溉命令执行状态
CREATE OR REPLACE FUNCTION get_latest_irrigation_command_status(device_id_param BIGINT)
RETURNS TABLE(
    device_id BIGINT,
    command_id BIGINT,
    execution_time TIMESTAMPTZ,
    command_type VARCHAR(50),
    execution_stage VARCHAR(30),
    response_time_ms INTEGER,
    error_message TEXT
) AS $$
BEGIN
    RETURN QUERY
    SELECT 
        icer.device_id,
        icer.command_id,
        icer.execution_time,
        icer.command_type,
        icer.execution_stage,
        icer.response_time_ms,
        icer.error_message
    FROM irrigation_command_execution_records icer
    WHERE icer.device_id = device_id_param
    ORDER BY icer.execution_time DESC
    LIMIT 1;
END;
$$ LANGUAGE plpgsql;

-- 计算AI决策成功率
CREATE OR REPLACE FUNCTION calculate_ai_decision_success_rate(
    device_id_param BIGINT, 
    execution_type_param VARCHAR(30), 
    time_range_hours INTEGER DEFAULT 24
)
RETURNS DECIMAL(5,4) AS $$
DECLARE
    success_rate DECIMAL(5,4);
BEGIN
    SELECT 
        CASE 
            WHEN COUNT(*) = 0 THEN 0.0000
            ELSE ROUND(
                COUNT(CASE WHEN execution_result = 'SUCCESS' THEN 1 END)::DECIMAL / COUNT(*)::DECIMAL, 
                4
            )
        END
    INTO success_rate
    FROM ai_decision_execution_records
    WHERE device_id = device_id_param
      AND execution_type = execution_type_param
      AND execution_time >= NOW() - (time_range_hours || ' hours')::INTERVAL;
    
    RETURN COALESCE(success_rate, 0.0000);
END;
$$ LANGUAGE plpgsql;

-- 添加函数注释
COMMENT ON FUNCTION get_latest_ai_decision_execution(BIGINT) IS '获取指定设备的最新AI决策执行记录';
COMMENT ON FUNCTION get_latest_irrigation_command_status(BIGINT) IS '获取指定设备的最新灌溉命令执行状态';
COMMENT ON FUNCTION calculate_ai_decision_success_rate(BIGINT, VARCHAR(30), INTEGER) IS '计算指定设备和AI类型在指定时间范围内的决策成功率';