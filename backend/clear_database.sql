-- Smart Irrigation System - 清空数据库脚本
-- 注意：此脚本会删除所有表中的数据，但保留表结构
-- 适用于PostgreSQL数据库

-- 开始事务
BEGIN;

-- 清空刷新令牌表（需要先清空，因为它引用了users表）
DELETE FROM refresh_tokens;

-- 清空系统日志表
DELETE FROM system_logs;

-- 清空用户表
DELETE FROM users;

-- 重置序列（自增ID）
ALTER SEQUENCE users_id_seq RESTART WITH 1;
ALTER SEQUENCE refresh_tokens_id_seq RESTART WITH 1;
ALTER SEQUENCE system_logs_id_seq RESTART WITH 1;

-- 提交事务
COMMIT;

-- 显示清空结果
SELECT 
    'users' as table_name, 
    COUNT(*) as remaining_records 
FROM users
UNION ALL
SELECT 
    'refresh_tokens' as table_name, 
    COUNT(*) as remaining_records 
FROM refresh_tokens
UNION ALL
SELECT 
    'system_logs' as table_name, 
    COUNT(*) as remaining_records 
FROM system_logs;