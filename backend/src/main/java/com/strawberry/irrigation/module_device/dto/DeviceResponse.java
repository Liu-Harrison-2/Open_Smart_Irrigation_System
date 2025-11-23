package com.strawberry.irrigation.module_device.dto;

import com.strawberry.irrigation.module_device.entity.Device;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 设备响应DTO
 * 说明：作为API返回载体，从Device实体映射核心展示字段。
 */
@Data
public class DeviceResponse {
    private Long id;
    private String deviceUid;
    private String name;
    private String type;
    private String status;
    private String zoneName;
    private String location;
    private String installPoint;
    private String firmwareVersion;
    private String networkType;
    private String powerType;
    private OffsetDateTime lastHeartbeat;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private String remark;

/**
 * DeviceResponse的构造函数，用于从Device对象创建DeviceResponse对象
 * @param d Device对象，包含设备的所有信息
 */
    public DeviceResponse(Device d) {
        // 设置设备ID
        this.id = d.getId();
        // 设置设备唯一标识符
        this.deviceUid = d.getDeviceUid();
        // 设置设备名称
        this.name = d.getName();
        // 设置设备类型
        this.type = d.getType();
        // 设置设备状态
        this.status = d.getStatus();
        // 设置设备所在区域名称
        this.zoneName = d.getZoneName();
        // 设置设备位置
        this.location = d.getLocation();
        // 设置设备安装点
        this.installPoint = d.getInstallPoint();
        // 设置设备固件版本
        this.firmwareVersion = d.getFirmwareVersion();
        // 设置设备网络类型
        this.networkType = d.getNetworkType();
        // 设置设备供电类型
        this.powerType = d.getPowerType();
        // 设置设备最后心跳时间
        this.lastHeartbeat = d.getLastHeartbeat();
        // 设置设备创建时间
        this.createdAt = d.getCreatedAt();
        // 设置设备更新时间
        this.updatedAt = d.getUpdatedAt();
        // 设置设备备注信息
        this.remark = d.getRemark();
    }
}