package com.strawberry.irrigation.common.enums;

/**
 * 错误代码枚举
 * 用于统一管理系统中的错误代码和错误信息
 */
public enum ErrorCode {
    // 通用错误
    SUCCESS(200, "操作成功"),
    SYSTEM_ERROR(500, "系统内部错误"),
    INTERNAL_ERROR(501, "内部错误"),
    PARAMETER_ERROR(400, "参数错误"),
    INVALID_OPERATION(405, "非法操作"),
    UNAUTHORIZED(401, "未授权访问"),
    FORBIDDEN(403, "禁止访问"),
    NOT_FOUND(404, "资源不存在"),
    
    // 用户相关错误
    USER_NOT_FOUND(1001, "用户不存在"),
    USER_ALREADY_EXISTS(1002, "用户已存在"),
    INVALID_CREDENTIALS(1003, "用户名或密码错误"),
    USER_DISABLED(1004, "用户已被禁用"),
    
    // 设备相关错误
    DEVICE_NOT_FOUND(2001, "设备不存在"),
    DEVICE_ALREADY_EXISTS(2002, "设备已存在"),
    DEVICE_OFFLINE(2003, "设备离线"),
    DEVICE_BUSY(2004, "设备忙碌"),
    INVALID_DEVICE_TYPE(2005, "无效的设备类型"),
    INVALID_DEVICE_STATUS(2006, "无效的设备状态"),
    
    // 命令相关错误
    COMMAND_NOT_FOUND(3001, "命令不存在"),
    COMMAND_EXECUTION_FAILED(3002, "命令执行失败"),
    COMMAND_TIMEOUT(3003, "命令执行超时"),
    INVALID_COMMAND_TYPE(3004, "无效的命令类型"),
    
    // 灌溉相关错误
    IRRIGATION_RULE_NOT_FOUND(4001, "灌溉规则不存在"),
    IRRIGATION_ALREADY_RUNNING(4002, "灌溉任务已在运行"),
    INSUFFICIENT_WATER_PRESSURE(4003, "水压不足"),
    SENSOR_DATA_UNAVAILABLE(4004, "传感器数据不可用"),
    
    // 认证相关错误
    TOKEN_EXPIRED(5001, "令牌已过期"),
    TOKEN_INVALID(5002, "无效的令牌"),
    REFRESH_TOKEN_EXPIRED(5003, "刷新令牌已过期"),
    
    // 数据验证错误
    VALIDATION_FAILED(6001, "数据验证失败"),
    DUPLICATE_DATA(6002, "数据重复"),
    DATA_INTEGRITY_VIOLATION(6003, "数据完整性违反"),
    PARAM_INVALID(6004, "参数无效"),
    
    // 网络通信错误
    NETWORK_ERROR(7001, "网络通信错误"),
    MQTT_CONNECTION_FAILED(7002, "MQTT连接失败"),
    DEVICE_COMMUNICATION_TIMEOUT(7003, "设备通信超时"),
    MQTT_SEND_ERROR(7004, "MQTT消息发送失败"),
    MQTT_SUBSCRIBE_ERROR(7005, "MQTT订阅失败"),

    // AI与外部服务错误
    AI_DECISION_ERROR(8001, "AI决策错误"),
    EXTERNAL_SERVICE_ERROR(8002, "外部服务错误");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    /**
     * 根据错误代码获取枚举值
     * @param code 错误代码
     * @return 对应的枚举值，如果不存在则返回null
     */
    public static ErrorCode fromCode(int code) {
        for (ErrorCode errorCode : ErrorCode.values()) {
            if (errorCode.getCode() == code) {
                return errorCode;
            }
        }
        return null;
    }
}