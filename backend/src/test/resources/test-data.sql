-- 测试数据初始化脚本
-- 为TestContainers PostgreSQL环境提供基础测试数据

-- 插入测试用户
INSERT INTO users (username, password_hash, real_name, phone_number, email, user_type, status, remark) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM7lbdxIoV5.4LYaVYIW', '系统管理员', '13800138000', 'admin@irrigation.com', 'ADMIN', 'ACTIVE', '系统管理员账户'),
('farmer1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM7lbdxIoV5.4LYaVYIW', '张三', '13800138001', 'farmer1@irrigation.com', 'FARMER', 'ACTIVE', '农户测试账户1'),
('farmer2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM7lbdxIoV5.4LYaVYIW', '李四', '13800138002', 'farmer2@irrigation.com', 'FARMER', 'ACTIVE', '农户测试账户2');

-- 插入测试设备
INSERT INTO devices (device_uid, name, type, status, zone_name, location, install_point, firmware_version, network_type, power_type, remark) VALUES
('DEV001', '网关设备1', 'GATEWAY', 'ONLINE', '区域A', '温室1', '入口处', 'v1.0.0', 'LTE', 'AC', '主网关设备'),
('DEV002', '控制器1', 'CONTROLLER', 'ONLINE', '区域A', '温室1', '控制柜', 'v1.0.0', 'WIFI', 'DC', '灌溉控制器'),
('DEV003', '阀门1', 'VALVE', 'OFFLINE', '区域A', '温室1', '管道1', 'v1.0.0', 'NONE', 'DC', '电磁阀'),
('DEV004', '传感器1', 'SENSOR', 'ONLINE', '区域A', '温室1', '土壤1', 'v1.0.0', 'NONE', 'BATTERY', '土壤湿度传感器');

-- 插入测试灌溉策略
INSERT INTO irrigation_strategies (name, description, conditions, actions, priority, is_active, remark) VALUES
('基础湿度策略', '当土壤湿度低于30%时启动灌溉', '{"humidity": {"min": 0, "max": 30}}', '{"irrigation": {"duration": 300, "intensity": "medium"}}', 1, true, '基础灌溉策略'),
('高温补水策略', '当温度超过35度且湿度低于50%时启动灌溉', '{"temperature": {"min": 35}, "humidity": {"max": 50}}', '{"irrigation": {"duration": 600, "intensity": "high"}}', 2, true, '高温环境补水策略');