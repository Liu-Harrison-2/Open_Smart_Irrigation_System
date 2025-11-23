package com.strawberry.irrigation.module_control.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.strawberry.irrigation.common.mybatis.JsonbStringTypeHandler;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 灌溉策略实体
 * 说明：定义不同的灌溉策略，包括规则、AI模型配置等
 * 表名：irrigation_strategies
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("irrigation_strategies")
public class IrrigationStrategy {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 策略名称
     */
    @TableField("strategy_name")
    private String strategyName;

    /**
     * 策略描述（数据库无该列，不持久化）
     */
    @TableField(exist = false)
    private String description;

    /**
     * 策略类型
     * MANUAL: 手动策略
     * RULE_BASED: 基于规则的策略
     * EDGE_AI: Edge AI策略
     * WEATHER_AI: 天气AI策略
     * HYBRID: 混合策略
     */
    @TableField("strategy_type")
    private String strategyType;

    /**
     * 策略配置（JSON格式）
     * 包含规则参数、AI模型配置、阈值设置等
     */
    @TableField(value = "configuration", typeHandler = JsonbStringTypeHandler.class)
    private String configuration;

    /**
     * 是否启用
     */
    @TableField("is_enabled")
    private Boolean isEnabled;

    /**
     * 优先级（数字越小优先级越高）
     */
    @TableField("priority")
    private Integer priority;

    /**
     * 适用的设备类型
     * ALL: 所有设备
     * SPRINKLER: 喷淋设备
     * DRIP: 滴灌设备
     * MICRO_SPRAY: 微喷设备
     */
    @TableField("applicable_device_types")
    private String applicableDeviceTypes;

    /**
     * 适用的作物类型
     */
    @TableField("applicable_crop_types")
    private String applicableCropTypes;

    /**
     * 适用的季节
     * ALL: 全年
     * SPRING: 春季
     * SUMMER: 夏季
     * AUTUMN: 秋季
     * WINTER: 冬季
     */
    @TableField("applicable_seasons")
    private String applicableSeasons;

    /**
     * 最小灌溉间隔（小时）
     */
    @TableField("min_irrigation_interval_hours")
    private Integer minIrrigationIntervalHours;

    /**
     * 最大灌溉时长（分钟）
     */
    @TableField("max_irrigation_duration_minutes")
    private Integer maxIrrigationDurationMinutes;

    /**
     * 土壤湿度阈值下限
     */
    @TableField("soil_moisture_threshold_min")
    private Double soilMoistureThresholdMin;

    /**
     * 土壤湿度阈值上限
     */
    @TableField("soil_moisture_threshold_max")
    private Double soilMoistureThresholdMax;

    /**
     * 温度阈值下限（摄氏度）
     */
    @TableField("temperature_threshold_min")
    private Double temperatureThresholdMin;

    /**
     * 温度阈值上限（摄氏度）
     */
    @TableField("temperature_threshold_max")
    private Double temperatureThresholdMax;

    /**
     * 湿度阈值下限（%）
     */
    @TableField("humidity_threshold_min")
    private Double humidityThresholdMin;

    /**
     * 湿度阈值上限（%）
     */
    @TableField("humidity_threshold_max")
    private Double humidityThresholdMax;

    /**
     * AI模型路径或标识
     */
    @TableField("ai_model_path")
    private String aiModelPath;

    /**
     * AI模型版本
     */
    @TableField("ai_model_version")
    private String aiModelVersion;

    /**
     * AI决策置信度阈值
     */
    @TableField("ai_confidence_threshold")
    private Double aiConfidenceThreshold;

    /**
     * 天气API配置（JSON格式）
     */
    @TableField(value = "weather_api_config", typeHandler = JsonbStringTypeHandler.class)
    private String weatherApiConfig;

    /**
     * 创建者用户ID（数据库无该列，不持久化）
     */
    @TableField(exist = false)
    private Long createdBy;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private OffsetDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private OffsetDateTime updatedAt;

    /**
     * 最后使用时间（数据库无该列，不持久化）
     */
    @TableField(exist = false)
    private OffsetDateTime lastUsedAt;

    /**
     * 使用次数
     */
    @TableField("usage_count")
    private Long usageCount;

    /**
     * 成功率（0.0-1.0）
     */
    @TableField("success_rate")
    private Double successRate;

    /**
     * 是否为默认策略
     */
    @TableField("is_default")
    private Boolean isDefault;

    /**
     * 策略版本（整数）
     */
    @TableField("version")
    private Integer version;

    /**
     * 备注信息
     */
    @TableField("remarks")
    private String remarks;
}