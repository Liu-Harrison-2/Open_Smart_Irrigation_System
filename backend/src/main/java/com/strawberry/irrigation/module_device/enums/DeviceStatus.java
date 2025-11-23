package com.strawberry.irrigation.module_device.enums;

/**
 * 设备状态枚举
 * 用于替代硬编码字符串，提高类型安全性
 */
public enum DeviceStatus {
    ONLINE("在线"),
    OFFLINE("离线"),
    INACTIVE("未激活"),
    FAULT("故障");

    private final String description;

    DeviceStatus(String description) {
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
    public static DeviceStatus fromString(String value) {
        if (value == null) {
            return null;
        }
        try {
            return DeviceStatus.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 检查字符串是否为有效的设备状态
     * @param value 待检查的字符串
     * @return 是否有效
     */
    public static boolean isValid(String value) {
        return fromString(value) != null;
    }
}