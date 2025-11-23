package com.strawberry.irrigation.module_device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

/**
 * 设备实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("devices")
public class Device {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 设备唯一标识（UID），用于设备绑定与查询
     * 约束：非空，长度4-64
     */
    @TableField("device_uid")
    @NotBlank(message = "设备UID不能为空")
    @Size(min = 4, max = 64, message = "设备UID长度需在4-64之间")
    private String deviceUid;

    /**
     * 设备名称，便于展示与识别
     * 约束：非空，最长100字符
     */
    @TableField("name")
    @NotBlank(message = "设备名称不能为空")
    @Size(max = 100, message = "设备名称不能超过100字符")
    private String name;

    /**
     * 设备类型
     * 取值：GATEWAY/CONTROLLER/VALVE/PUMP/SENSOR
     */
    @TableField("type")
    @NotBlank(message = "设备类型不能为空")
    private String type; // GATEWAY/CONTROLLER/VALVE/PUMP/SENSOR

    /**
     * 设备状态
     * 取值：ONLINE/OFFLINE/INACTIVE/FAULT
     */
    @TableField("status")
    private String status; // ONLINE/OFFLINE/INACTIVE/FAULT

    /**
     * 所属分区名称（可选），用于区域化管理
     */
    @TableField("zone_name")
    private String zoneName;

    /**
     * 设备地理位置或定位描述（可选）
     */
    @TableField("location")
    private String location;

    /**
     * 设备安装点位或具体安装位置描述（可选）
     */
    @TableField("install_point")
    private String installPoint;

    /**
     * 固件版本（可选），用于运维追踪
     */
    @TableField("firmware_version")
    private String firmwareVersion;

    /**
     * 网络类型
     * 取值：LTE/WIFI/ETH/NONE
     */
    @TableField("network_type")
    private String networkType; // LTE/WIFI/ETH/NONE

    /**
     * 供电类型
     * 取值：AC/DC/SOLAR/BATTERY
     */
    @TableField("power_type")
    private String powerType;   // AC/DC/SOLAR/BATTERY

    /**
     * 最近一次心跳时间（由心跳上报更新）
     */
    @TableField("last_heartbeat")
    private OffsetDateTime lastHeartbeat;

    /**
     * 记录创建时间（系统生成）
     */
    @TableField("created_at")
    private OffsetDateTime createdAt;

    /**
     * 记录最后更新时间（系统生成）
     */
    @TableField("updated_at")
    private OffsetDateTime updatedAt;

    /**
     * 备注信息（可选），用于补充说明
     */
    @TableField("remark")
    private String remark;
}