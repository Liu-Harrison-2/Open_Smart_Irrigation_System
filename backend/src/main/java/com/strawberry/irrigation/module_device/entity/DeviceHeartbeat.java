package com.strawberry.irrigation.module_device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 设备心跳记录实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("device_heartbeats")
public class DeviceHeartbeat {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联设备ID
     */
    @TableField("device_id")
    private Long deviceId;

    /**
     * 心跳发生时间
     */
    @TableField("heartbeat_time")
    private OffsetDateTime heartbeatTime;

    /**
     * 心跳时设备状态（ONLINE/OFFLINE/INACTIVE/FAULT）
     */
    @TableField("status")
    private String status;

    /**
     * 信号强度（RSSI）
     */
    @TableField("rssi")
    private Integer rssi;

    /**
     * 设备电压（单位：伏）
     */
    @TableField("voltage")
    private Double voltage;

    /**
     * 附加载荷（JSON对象），上报额外信息
     */
    @TableField("payload")
    private Object payload; // JSONB类型，存储JSON对象

    /**
     * 记录创建时间（系统生成）
     */
    @TableField("created_at")
    private OffsetDateTime createdAt;
}