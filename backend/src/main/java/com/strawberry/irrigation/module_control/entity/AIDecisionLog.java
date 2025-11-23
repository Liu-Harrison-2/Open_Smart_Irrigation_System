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
 * AI决策日志实体
 * 说明：记录AI系统的决策过程和结果，用于分析和优化AI模型
 * 表名：ai_decision_logs
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("ai_decision_logs")
public class AIDecisionLog {

    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 关联设备ID
     */
    @TableField("device_id")
    private Long deviceId;

    /**
     * 设备UID
     */
    @TableField("device_uid")
    private String deviceUid;

    /**
     * AI决策类型
     * EDGE_AI: Edge AI决策
     * WEATHER_AI: 天气AI决策
     * HYBRID: 混合决策
     * RULE_BASED: 规则决策
     */
    @TableField("decision_type")
    private String decisionType;

    /**
     * 输入数据（JSON格式）
     * 包含传感器数据、天气数据、历史数据等
     */
    @TableField(value = "input_data", typeHandler = JsonbStringTypeHandler.class)
    private String inputData;

    /**
     * 决策结果
     * IRRIGATE: 需要灌溉
     * NO_IRRIGATE: 不需要灌溉
     * DELAY: 延迟灌溉
     * EMERGENCY: 紧急灌溉
     */
    @TableField(value = "decision_result", typeHandler = JsonbStringTypeHandler.class)
    private String decisionResult;

    /**
     * 决策置信度（0.0-1.0）
     */
    @TableField("confidence_score")
    private Double confidenceScore;

    /**
     * 推荐灌溉时长（秒）
     */
    @TableField("recommended_duration")
    private Integer recommendedDuration;

    /**
     * 推荐灌溉强度（0.0-1.0）
     */
    @TableField("recommended_intensity")
    private Double recommendedIntensity;

    /**
     * 决策原因/解释
     */
    @TableField("decision_reason")
    private String decisionReason;

    /**
     * 使用的AI模型版本
     */
    @TableField("model_version")
    private String modelVersion;

    /**
     * 决策处理时间（毫秒）
     */
    @TableField("processing_time_ms")
    private Long processingTimeMs;

    /**
     * 传感器数据快照（JSON格式）
     */
    @TableField(value = "sensor_data_snapshot", typeHandler = JsonbStringTypeHandler.class)
    private String sensorSnapshot;

    /**
     * 天气数据快照（JSON格式）
     */
    @TableField(value = "weather_data_snapshot", typeHandler = JsonbStringTypeHandler.class)
    private String weatherSnapshot;

    /**
     * 历史数据快照（JSON格式）
     */
    @TableField(value = "historical_data_snapshot", typeHandler = JsonbStringTypeHandler.class)
    private String historySummary;

    /**
     * 是否被用户接受（当前表结构无该字段，避免持久化）
     */
    @TableField(exist = false)
    private Boolean userAccepted;

    /**
     * 用户反馈
     */
    @TableField("user_feedback")
    private String userFeedback;

    /**
     * 实际执行结果
     * SUCCESS: 执行成功
     * FAILED: 执行失败
     * CANCELLED: 被取消
     * TIMEOUT: 超时
     */
    @TableField("execution_result")
    private String executionResult;

    /**
     * 关联的灌溉命令ID
     */
    @TableField("irrigation_command_id")
    private Long irrigationCommandId;

    /**
     * 决策时间
     */
    @TableField(exist = false)
    private OffsetDateTime decisionTime;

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
     * 环境上下文（JSON格式）
     * 包含季节、时间段、特殊事件等上下文信息
     */
    @TableField(value = "environment_context", typeHandler = JsonbStringTypeHandler.class)
    private String environmentContext;

    /**
     * 决策标签（用于机器学习训练）
     */
    @TableField("decision_label")
    private String decisionLabel;

    /**
     * 是否用于训练（当前表结构无该字段，避免持久化）
     */
    @TableField(exist = false)
    private Boolean usedForTraining;

    /**
     * 备注信息
     */
    @TableField("remarks")
    private String remarks;
}