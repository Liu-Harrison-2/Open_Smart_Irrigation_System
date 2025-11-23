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
 * 传感器数据实体
 * 用于存储各种传感器采集到的环境数据，如土壤湿度、温度、光照等
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("sensor_data")
public class SensorData {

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
     * 传感器类型
     * 取值：SOIL_HUMIDITY（土壤湿度）/TEMPERATURE（温度）/LIGHT（光照）/AIR_HUMIDITY（空气湿度）
     */
    @TableField("sensor_type")
    private String sensorType; // SOIL_HUMIDITY/TEMPERATURE/LIGHT/AIR_HUMIDITY

    /**
     * 传感器数值
     */
    @TableField("value")
    private BigDecimal value;

    /**
     * 单位
     * 示例：%（百分比）, °C（摄氏度）, lux（勒克斯）等
     */
    @TableField("unit")
    private String unit; // %, °C, lux, etc.

    /**
     * 区域名称
     */
    @TableField("zone_name")
    private String zoneName;

    /**
     * 数据采集时间
     */
    @TableField("collected_at")
    private OffsetDateTime collectedAt;

    /**
     * 记录创建时间
     */
    @TableField("created_at")
    private OffsetDateTime createdAt;

    /**
     * 原始数据（JSON格式）
     * 存储传感器传来的原始信息，可能包含额外的元数据
     */
    @TableField("raw_data")
    private String rawData; // JSON格式的原始数据
}