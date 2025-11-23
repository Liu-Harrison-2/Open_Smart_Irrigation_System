package com.strawberry.irrigation.module_device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 灌溉记录实体
 * 用于记录设备执行的灌溉操作相关信息，包括时间、用水量、状态等
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("irrigation_records")
public class IrrigationRecord {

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
     * 区域名称
     */
    @TableField("zone_name")
    private String zoneName;

    /**
     * 灌溉类型
     * 取值：MANUAL（手动）/AUTO（自动）/SCHEDULED（计划）
     */
    @TableField("irrigation_type")
    private String irrigationType; // MANUAL/AUTO/SCHEDULED

    /**
     * 开始时间
     */
    @TableField("start_time")
    private OffsetDateTime startTime;

    /**
     * 结束时间
     */
    @TableField("end_time")
    private OffsetDateTime endTime;

    /**
     * 持续时间（分钟）
     */
    @TableField("duration_minutes")
    private Integer durationMinutes;

    /**
     * 用水量（升）
     */
    @TableField("water_volume_liters")
    private BigDecimal waterVolumeLiters;

    /**
     * 水流速率（升/分钟）
     */
    @TableField("flow_rate")
    private BigDecimal flowRate; // L/min

    /**
     * 水压（bar）
     */
    @TableField("pressure")
    private BigDecimal pressure; // bar

    /**
     * 状态
     * 取值：RUNNING（运行中）/COMPLETED（已完成）/STOPPED（已停止）/FAILED（失败）
     */
    @TableField("status")
    private String status; // RUNNING/COMPLETED/STOPPED/FAILED

    /**
     * 触发者
     * 取值：USER_ID（用户ID）或SYSTEM（系统）
     */
    @TableField("triggered_by")
    private String triggeredBy; // USER_ID or SYSTEM

    /**
     * 记录创建时间
     */
    @TableField("created_at")
    private OffsetDateTime createdAt;

    /**
     * 备注信息
     */
    @TableField("remark")
    private String remark;
}