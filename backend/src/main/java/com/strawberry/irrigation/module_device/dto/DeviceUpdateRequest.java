package com.strawberry.irrigation.module_device.dto;

import lombok.Data;

/**
 * 更新设备请求
 * 说明：可选字段更新；未提供的字段不变。
 */
@Data
public class DeviceUpdateRequest {
    private String name;
    /**
     * 设备状态
     * 取值：ONLINE/OFFLINE/INACTIVE/FAULT
     */
    private String status;      // ONLINE/OFFLINE/INACTIVE/FAULT
    private String zoneName;
    private String location;
    private String installPoint;
    private String firmwareVersion;
    /**
     * 网络类型
     * 取值：LTE/WIFI/ETH/NONE
     */
    private String networkType; // LTE/WIFI/ETH/NONE
    /**
     * 供电类型
     * 取值：AC/DC/SOLAR/BATTERY
     */
    private String powerType;   // AC/DC/SOLAR/BATTERY
    private String remark;
}