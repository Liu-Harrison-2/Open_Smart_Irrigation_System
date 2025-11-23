package com.strawberry.irrigation.common.enums;

/**
 * 命令类型枚举
 * 用于统一管理系统中的各种设备命令类型
 */
public enum CommandType {
    // 阀门控制命令
    OPEN_VALVE("打开阀门"),
    CLOSE_VALVE("关闭阀门"),
    ADJUST_VALVE("调节阀门"),
    
    // 水泵控制命令
    START_PUMP("启动水泵"),
    STOP_PUMP("停止水泵"),
    ADJUST_PUMP_SPEED("调节水泵转速"),
    
    // 灌溉控制命令
    START_IRRIGATION("开始灌溉"),
    STOP_IRRIGATION("停止灌溉"),
    PAUSE_IRRIGATION("暂停灌溉"),
    RESUME_IRRIGATION("恢复灌溉"),
    
    // 传感器命令
    READ_SENSOR("读取传感器数据"),
    CALIBRATE_SENSOR("校准传感器"),
    
    // 系统命令
    SYSTEM_RESET("系统重置"),
    FIRMWARE_UPDATE("固件更新"),
    CONFIG_UPDATE("配置更新"),
    
    // 设备管理命令
    DEVICE_REGISTER("设备注册"),
    DEVICE_UNREGISTER("设备注销"),
    HEARTBEAT("心跳检测");

    private final String description;

    CommandType(String description) {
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
    public static CommandType fromString(String value) {
        if (value == null) {
            return null;
        }
        try {
            return CommandType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 检查字符串是否为有效的命令类型
     * @param value 待检查的字符串
     * @return 是否有效
     */
    public static boolean isValid(String value) {
        return fromString(value) != null;
    }
}