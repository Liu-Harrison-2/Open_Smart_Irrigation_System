package com.strawberry.irrigation.common.enums;

/**
 * 命令状态枚举
 * 用于统一管理系统中的命令执行状态
 */
public enum CommandStatus {
    PENDING("待执行"),
    EXECUTING("执行中"),
    COMPLETED("已完成"),
    FAILED("执行失败"),
    CANCELLED("已取消"),
    TIMEOUT("执行超时");

    private final String description;

    CommandStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 根据字符串获取枚举值
     * @param value 字符串值
     * @return 对应的枚举值，如果不存在则返回null
     */
    public static CommandStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        try {
            return CommandStatus.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 检查字符串是否为有效的命令状态
     * @param value 待检查的字符串
     * @return 是否有效
     */
    public static boolean isValid(String value) {
        return fromString(value) != null;
    }
}