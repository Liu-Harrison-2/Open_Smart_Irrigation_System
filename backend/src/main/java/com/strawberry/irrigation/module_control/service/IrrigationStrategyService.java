package com.strawberry.irrigation.module_control.service;

import com.strawberry.irrigation.module_control.entity.IrrigationStrategy;

import java.util.List;
import java.util.Map;

/**
 * 灌溉策略服务接口
 * 说明：提供灌溉策略的管理和应用功能
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
public interface IrrigationStrategyService {

    /**
     * 创建灌溉策略
     * 
     * @param strategy 策略信息
     * @return 创建的策略
     */
    IrrigationStrategy createStrategy(IrrigationStrategy strategy);

    /**
     * 更新灌溉策略
     * 
     * @param strategyId 策略ID
     * @param strategy 更新的策略信息
     * @return 更新后的策略
     */
    IrrigationStrategy updateStrategy(Long strategyId, IrrigationStrategy strategy);

    /**
     * 删除灌溉策略
     * 
     * @param strategyId 策略ID
     * @return 是否删除成功
     */
    boolean deleteStrategy(Long strategyId);

    /**
     * 根据ID获取策略
     * 
     * @param strategyId 策略ID
     * @return 策略信息
     */
    IrrigationStrategy getStrategyById(Long strategyId);

    /**
     * 获取所有启用的策略
     * 
     * @return 启用的策略列表
     */
    List<IrrigationStrategy> getEnabledStrategies();

    /**
     * 根据策略类型获取策略
     * 
     * @param strategyType 策略类型
     * @return 策略列表
     */
    List<IrrigationStrategy> getStrategiesByType(String strategyType);

    /**
     * 为设备选择最佳策略
     * 
     * @param deviceUid 设备UID
     * @param deviceType 设备类型
     * @param cropType 作物类型
     * @param season 季节
     * @return 最佳策略
     */
    IrrigationStrategy selectBestStrategy(String deviceUid, String deviceType, String cropType, String season);

    /**
     * 根据设备与策略类型获取最佳策略
     * 
     * @param deviceUid 设备UID
     * @param strategyType 策略类型（如 EDGE_AI / WEATHER_AI / RULE_BASED）
     * @return 最佳策略（按优先级与启用状态选择），若无则返回默认策略或 null
     */
    IrrigationStrategy getBestStrategyForDevice(String deviceUid, String strategyType);

    /**
     * 获取默认策略
     * 
     * @return 默认策略
     */
    IrrigationStrategy getDefaultStrategy();

    /**
     * 设置默认策略
     * 
     * @param strategyId 策略ID
     * @return 是否设置成功
     */
    boolean setDefaultStrategy(Long strategyId);

    /**
     * 启用或禁用策略
     * 
     * @param strategyId 策略ID
     * @param enabled 是否启用
     * @return 是否操作成功
     */
    boolean toggleStrategy(Long strategyId, boolean enabled);

    /**
     * 应用策略进行决策
     * 
     * @param strategyId 策略ID
     * @param deviceUid 设备UID
     * @param sensorData 传感器数据
     * @return 策略决策结果
     */
    StrategyDecisionResult applyStrategy(Long strategyId, String deviceUid, Map<String, Object> sensorData);

    /**
     * 验证策略配置
     * 
     * @param strategy 策略信息
     * @return 验证结果
     */
    StrategyValidationResult validateStrategy(IrrigationStrategy strategy);

    /**
     * 复制策略
     * 
     * @param strategyId 源策略ID
     * @param newName 新策略名称
     * @return 复制的策略
     */
    IrrigationStrategy cloneStrategy(Long strategyId, String newName);

    /**
     * 获取策略使用统计
     * 
     * @return 使用统计列表
     */
    List<StrategyUsageStats> getUsageStatistics();

    /**
     * 更新策略成功率
     * 
     * @param strategyId 策略ID
     * @param successful 是否成功
     * @return 是否更新成功
     */
    boolean updateStrategySuccessRate(Long strategyId, boolean successful);

    /**
     * 导入策略配置
     * 
     * @param configJson 配置JSON
     * @return 导入的策略列表
     */
    List<IrrigationStrategy> importStrategies(String configJson);

    /**
     * 导出策略配置
     * 
     * @param strategyIds 策略ID列表
     * @return 配置JSON
     */
    String exportStrategies(List<Long> strategyIds);

    /**
     * 策略决策结果类
     */
    class StrategyDecisionResult {
        private Long strategyId;
        private String strategyName;
        private String decision;
        private Integer recommendedDuration;
        private Double recommendedIntensity;
        private String reason;
        private Double confidence;
        private Map<String, Object> parameters;
        private boolean shouldIrrigate;

        // Constructors
        public StrategyDecisionResult() {}

        public StrategyDecisionResult(Long strategyId, String strategyName, String decision, String reason) {
            this.strategyId = strategyId;
            this.strategyName = strategyName;
            this.decision = decision;
            this.reason = reason;
        }

        // Getters and Setters
        public Long getStrategyId() { return strategyId; }
        public void setStrategyId(Long strategyId) { this.strategyId = strategyId; }

        public String getStrategyName() { return strategyName; }
        public void setStrategyName(String strategyName) { this.strategyName = strategyName; }

        public String getDecision() { return decision; }
        public void setDecision(String decision) { this.decision = decision; }

        public Integer getRecommendedDuration() { return recommendedDuration; }
        public void setRecommendedDuration(Integer recommendedDuration) { this.recommendedDuration = recommendedDuration; }

        public Double getRecommendedIntensity() { return recommendedIntensity; }
        public void setRecommendedIntensity(Double recommendedIntensity) { this.recommendedIntensity = recommendedIntensity; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }

        public Double getConfidence() { return confidence; }
        public void setConfidence(Double confidence) { this.confidence = confidence; }

        public Map<String, Object> getParameters() { return parameters; }
        public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }

        public boolean isShouldIrrigate() { return shouldIrrigate; }
        public void setShouldIrrigate(boolean shouldIrrigate) { this.shouldIrrigate = shouldIrrigate; }
    }

    /**
     * 策略验证结果类
     */
    class StrategyValidationResult {
        private boolean valid;
        private List<String> errors;
        private List<String> warnings;

        // Constructors
        public StrategyValidationResult() {}

        public StrategyValidationResult(boolean valid) {
            this.valid = valid;
        }

        // Getters and Setters
        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }

        public List<String> getErrors() { return errors; }
        public void setErrors(List<String> errors) { this.errors = errors; }

        public List<String> getWarnings() { return warnings; }
        public void setWarnings(List<String> warnings) { this.warnings = warnings; }
    }

    /**
     * 策略使用统计类
     */
    class StrategyUsageStats {
        private Long strategyId;
        private String strategyName;
        private String strategyType;
        private Long usageCount;
        private Double successRate;
        private String lastUsedAt;
        private Double averageConfidence;

        // Constructors
        public StrategyUsageStats() {}

        // Getters and Setters
        public Long getStrategyId() { return strategyId; }
        public void setStrategyId(Long strategyId) { this.strategyId = strategyId; }

        public String getStrategyName() { return strategyName; }
        public void setStrategyName(String strategyName) { this.strategyName = strategyName; }

        public String getStrategyType() { return strategyType; }
        public void setStrategyType(String strategyType) { this.strategyType = strategyType; }

        public Long getUsageCount() { return usageCount; }
        public void setUsageCount(Long usageCount) { this.usageCount = usageCount; }

        public Double getSuccessRate() { return successRate; }
        public void setSuccessRate(Double successRate) { this.successRate = successRate; }

        public String getLastUsedAt() { return lastUsedAt; }
        public void setLastUsedAt(String lastUsedAt) { this.lastUsedAt = lastUsedAt; }

        public Double getAverageConfidence() { return averageConfidence; }
        public void setAverageConfidence(Double averageConfidence) { this.averageConfidence = averageConfidence; }
    }
}