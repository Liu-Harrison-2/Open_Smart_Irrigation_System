package com.strawberry.irrigation.module_device.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 创建设备请求
 * 字段包含基础校验：UID/名称/类型等；网络与供电可选。
 */
@Data
public class DeviceCreateRequest {
    /**
     * 设备唯一标识（UID），作为设备绑定与心跳上报的主键
     * 约束：非空，长度4-64
     */
    @NotBlank(message = "设备UID不能为空")
    @Size(min = 4, max = 64, message = "设备UID长度需在4-64之间")
    private String deviceUid;

    /**
     * 设备名称，便于管理与展示
     * 约束：非空，最长100字符
     */
    @NotBlank(message = "设备名称不能为空")
    @Size(max = 100, message = "设备名称不能超过100字符")
    private String name;

    /**
     * 设备类型
     * 取值：GATEWAY/CONTROLLER/VALVE/PUMP/SENSOR
     */
    @NotBlank(message = "设备类型不能为空")
    private String type; // GATEWAY/CONTROLLER/VALVE/PUMP/SENSOR

    /**
     * 所属分区名称（可选），用于区域化管理
     */
    private String zoneName;
    /**
     * 设备地理位置或定位描述（可选）
     */
    private String location;
    /**
     * 设备安装点位或具体安装位置描述（可选）
     */
    private String installPoint;
    /**
     * 固件版本（可选），用于运维追踪
     */
    private String firmwareVersion;
    /**
     * 网络类型（可选）
     * 取值：LTE/WIFI/ETH/NONE
     */
    private String networkType; // LTE/WIFI/ETH/NONE
    /**
     * 供电类型（可选）
     * 取值：AC/DC/SOLAR/BATTERY
     */
    private String powerType;   // AC/DC/SOLAR/BATTERY
    /**
     * 备注信息（可选），用于补充说明
     */
    private String remark;
}