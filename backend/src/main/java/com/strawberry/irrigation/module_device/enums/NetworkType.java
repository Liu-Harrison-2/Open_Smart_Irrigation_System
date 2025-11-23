package com.strawberry.irrigation.module_device.enums;

/**
 * 网络类型枚举
 * 用于替代硬编码字符串，提高类型安全性
 */
public enum NetworkType {
    LTE("4G网络"),
    WIFI("WiFi网络"),
    ETH("以太网"),
    NONE("无网络");

    private final String description;

    NetworkType(String description) {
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
    public static NetworkType fromString(String value) {
        if (value == null) {
            return null;
        }
        try {
            return NetworkType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 检查字符串是否为有效的网络类型
     * @param value 待检查的字符串
     * @return 是否有效
     */
    public static boolean isValid(String value) {
        return fromString(value) != null;
    }
}