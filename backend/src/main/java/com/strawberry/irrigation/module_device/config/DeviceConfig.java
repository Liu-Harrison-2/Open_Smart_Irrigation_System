package com.strawberry.irrigation.module_device.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 设备配置
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "irrigation.device")
public class DeviceConfig {

    /**
     * 设备心跳超时时间（分钟）
     */
    private int heartbeatTimeoutMinutes = 10;

    /**
     * 命令超时时间（分钟）
     */
    private int commandTimeoutMinutes = 5;

    /**
     * 设备离线检查间隔（分钟）
     */
    private int offlineCheckIntervalMinutes = 5;

    /**
     * 最大重试次数
     */
    private int maxRetryCount = 3;

    /**
     * MQTT主题前缀
     */
    private String mqttTopicPrefix = "irrigation";

    /**
     * 是否启用设备状态监控
     */
    private boolean enableStatusMonitoring = true;

    /**
     * 是否启用命令超时处理
     */
    private boolean enableCommandTimeout = true;
}