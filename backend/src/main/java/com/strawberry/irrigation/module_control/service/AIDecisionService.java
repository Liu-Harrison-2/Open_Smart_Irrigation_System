package com.strawberry.irrigation.module_control.service;

import com.strawberry.irrigation.module_control.entity.AIDecisionLog;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * AI决策服务接口
 * 说明：提供AI决策相关的业务逻辑，包括Edge AI、Weather AI等决策功能
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
public interface AIDecisionService {

    /**
     * Edge AI决策（ESP32小模型）
     * 
     * @param deviceUid 设备UID
     * @param sensorData 传感器数据
     * @return AI决策结果
     */
    AIDecisionResult makeEdgeAIDecision(String deviceUid, Map<String, Object> sensorData);

    /**
     * Weather AI决策（基于天气数据）
     * 
     * @param deviceUid 设备UID
     * @param sensorData 传感器数据
     * @param weatherData 天气数据
     * @return AI决策结果
     */
    AIDecisionResult makeWeatherAIDecision(String deviceUid, Map<String, Object> contextData);

    /**
     * 混合AI决策（结合多种AI模型）
     * 
     * @param deviceUid 设备UID
     * @param sensorData 传感器数据
     * @param weatherData 天气数据
     * @param historicalData 历史数据
     * @return AI决策结果
     */
    AIDecisionResult makeHybridAIDecision(String deviceUid, Map<String, Object> allData);

    /**
     * 基于规则的决策
     * 
     * @param deviceUid 设备UID
     * @param sensorData 传感器数据
     * @param strategyId 策略ID
     * @return 决策结果
     */
    AIDecisionResult makeRuleBasedDecision(String deviceUid, Map<String, Object> data);

    /**
     * 通用AI决策入口，根据决策类型路由到具体实现
     *
     * @param deviceUid 设备UID
     * @param decisionType 决策类型（EDGE_AI/WEATHER_AI/HYBRID_AI/RULE_BASED）
     * @param data 决策所需的数据（传感器/上下文/混合）
     * @return AI决策结果
     */
    AIDecisionResult makeDecision(String deviceUid, String decisionType, Map<String, Object> data);

    /**
     * 处理ESP32设备的AI决策请求
     * 
     * @param deviceUid 设备UID
     * @param requestData ESP32发送的请求数据
     * @return AI决策响应
     */
    ESP32AIResponse processESP32AIRequest(Map<String, Object> requestData);

    /**
     * 记录AI决策日志
     * 
     * @param decisionResult 决策结果
     * @return 决策日志ID
     */
    void logAIDecision(String deviceUid, String decisionType, Map<String, Object> inputData,
                       AIDecisionResult result, Map<String, Object> weatherData,
                       Map<String, Object> historyData);

    /**
     * 更新AI决策反馈
     * 
     * @param decisionLogId 决策日志ID
     * @param userAccepted 用户是否接受
     * @param userFeedback 用户反馈
     * @return 是否更新成功
     */
    void updateDecisionFeedback(Long logId, String feedback, String executionResult);

    /**
     * 获取AI决策历史
     * 
     * @param deviceUid 设备UID
     * @param limit 限制数量
     * @return 决策历史列表
     */
    List<AIDecisionLog> getDecisionHistory(String deviceUid, String decisionType,
                                           OffsetDateTime startTime, OffsetDateTime endTime);

    /**
     * 获取AI模型性能统计
     * 
     * @param modelVersion 模型版本
     * @param days 统计天数
     * @return 性能统计
     */
    AIModelPerformance getModelPerformance(String modelVersion, OffsetDateTime startTime, OffsetDateTime endTime);

    /**
     * 训练AI模型（基于历史数据和反馈）
     * 
     * @param modelType 模型类型
     * @return 训练结果
     */
    AITrainingResult trainModel(String modelType, Map<String, Object> trainingConfig);

    /**
     * 获取灌溉建议
     * 
     * @param deviceUid 设备UID
     * @param decisionType 决策类型
     * @param sensorData 传感器数据
     * @return 灌溉建议
     */
    IrrigationRecommendation getIrrigationRecommendation(String deviceUid, String strategy, Map<String, Object> sensorData);

    /**
     * AI决策结果类
     */
    class AIDecisionResult {
        private String deviceUid;
        private String decisionType;
        private String decisionResult;
        private Double confidenceScore;
        private Integer recommendedDuration;
        private Double recommendedIntensity;
        private String decisionReason;
        private String modelVersion;
        private Long processingTimeMs;
        private Map<String, Object> inputData;
        private Map<String, Object> environmentContext;

        public AIDecisionResult() {}

        public AIDecisionResult(String deviceUid, String decisionType, String decisionResult,
                                Double confidenceScore, String decisionReason) {
            this.deviceUid = deviceUid;
            this.decisionType = decisionType;
            this.decisionResult = decisionResult;
            this.confidenceScore = confidenceScore;
            this.decisionReason = decisionReason;
        }

        public String getDeviceUid() { return deviceUid; }
        public void setDeviceUid(String deviceUid) { this.deviceUid = deviceUid; }

        public String getDecisionType() { return decisionType; }
        public void setDecisionType(String decisionType) { this.decisionType = decisionType; }

        public String getDecisionResult() { return decisionResult; }
        public void setDecisionResult(String decisionResult) { this.decisionResult = decisionResult; }

        public Double getConfidenceScore() { return confidenceScore; }
        public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }

        public Integer getRecommendedDuration() { return recommendedDuration; }
        public void setRecommendedDuration(Integer recommendedDuration) { this.recommendedDuration = recommendedDuration; }

        public Double getRecommendedIntensity() { return recommendedIntensity; }
        public void setRecommendedIntensity(Double recommendedIntensity) { this.recommendedIntensity = recommendedIntensity; }

        public String getDecisionReason() { return decisionReason; }
        public void setDecisionReason(String decisionReason) { this.decisionReason = decisionReason; }

        public String getModelVersion() { return modelVersion; }
        public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }

        public Long getProcessingTimeMs() { return processingTimeMs; }
        public void setProcessingTimeMs(Long processingTimeMs) { this.processingTimeMs = processingTimeMs; }

        public Map<String, Object> getInputData() { return inputData; }
        public void setInputData(Map<String, Object> inputData) { this.inputData = inputData; }

        public Map<String, Object> getEnvironmentContext() { return environmentContext; }
        public void setEnvironmentContext(Map<String, Object> environmentContext) { this.environmentContext = environmentContext; }

        // Compatibility aliases used by implementation
        public Double getConfidence() { return getConfidenceScore(); }
        public void setConfidence(Double confidence) { setConfidenceScore(confidence); }
        public String getReason() { return getDecisionReason(); }
        public void setReason(String reason) { setDecisionReason(reason); }
        public boolean isRecommendIrrigation() {
            return "IRRIGATE".equalsIgnoreCase(this.decisionResult) || "IRRIGATION".equalsIgnoreCase(this.decisionResult) ||
                   "START".equalsIgnoreCase(this.decisionResult) || Boolean.TRUE.toString().equalsIgnoreCase(this.decisionResult);
        }
        public void setRecommendIrrigation(boolean recommend) {
            this.decisionResult = recommend ? "IRRIGATE" : "NO_ACTION";
        }
    }

    /**
     * ESP32 AI响应类
     */
    class ESP32AIResponse {
        private String action;
        private Integer duration;
        private Double intensity;
        private String reason;
        private Double confidence;
        private Map<String, Object> parameters;

        // Extended fields used by implementation
        private Boolean recommendIrrigation;
        private Integer recommendedDuration;
        private Double recommendedIntensity;
        private String modelVersion;
        private Long processingTimeMs;
        private OffsetDateTime timestamp;

        public ESP32AIResponse() {}

        public ESP32AIResponse(String action, Integer duration, Double intensity, String reason, Double confidence) {
            this.action = action;
            this.duration = duration;
            this.intensity = intensity;
            this.reason = reason;
            this.confidence = confidence;
        }

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public Integer getDuration() { return duration; }
        public void setDuration(Integer duration) { this.duration = duration; }
        public Double getIntensity() { return intensity; }
        public void setIntensity(Double intensity) { this.intensity = intensity; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public Double getConfidence() { return confidence; }
        public void setConfidence(Double confidence) { this.confidence = confidence; }
        public Map<String, Object> getParameters() { return parameters; }
        public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }

        public Boolean isRecommendIrrigation() { return recommendIrrigation; }
        public void setRecommendIrrigation(Boolean recommendIrrigation) { this.recommendIrrigation = recommendIrrigation; }
        public Integer getRecommendedDuration() { return recommendedDuration; }
        public void setRecommendedDuration(Integer recommendedDuration) { this.recommendedDuration = recommendedDuration; }
        public Double getRecommendedIntensity() { return recommendedIntensity; }
        public void setRecommendedIntensity(Double recommendedIntensity) { this.recommendedIntensity = recommendedIntensity; }
        public String getModelVersion() { return modelVersion; }
        public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }
        public Long getProcessingTimeMs() { return processingTimeMs; }
        public void setProcessingTimeMs(Long processingTimeMs) { this.processingTimeMs = processingTimeMs; }
        public OffsetDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(OffsetDateTime timestamp) { this.timestamp = timestamp; }
    }

    /**
     * AI模型性能统计类
     */
    class AIModelPerformance {
        private String modelVersion;
        private Integer totalDecisions;
        private Double averageConfidence;
        private Double accuracyRate;
        private Long averageProcessingTimeMs;

        public AIModelPerformance() {}

        public String getModelVersion() { return modelVersion; }
        public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }
        public Integer getTotalDecisions() { return totalDecisions; }
        public void setTotalDecisions(Integer totalDecisions) { this.totalDecisions = totalDecisions; }
        public Double getAverageConfidence() { return averageConfidence; }
        public void setAverageConfidence(Double averageConfidence) { this.averageConfidence = averageConfidence; }
        public Double getAccuracyRate() { return accuracyRate; }
        public void setAccuracyRate(Double accuracyRate) { this.accuracyRate = accuracyRate; }
        public Long getAverageProcessingTimeMs() { return averageProcessingTimeMs; }
        public void setAverageProcessingTimeMs(Long averageProcessingTimeMs) { this.averageProcessingTimeMs = averageProcessingTimeMs; }
    }

    /**
     * AI训练结果类
     */
    class AITrainingResult {
        private String modelType;
        private OffsetDateTime trainingStartTime;
        private OffsetDateTime trainingEndTime;
        private Boolean success;
        private String newModelVersion;
        private Double trainingAccuracy;
        private Double validationAccuracy;
        private Double trainingLoss;
        private String message;

        public AITrainingResult() {}

        public String getModelType() { return modelType; }
        public void setModelType(String modelType) { this.modelType = modelType; }
        public OffsetDateTime getTrainingStartTime() { return trainingStartTime; }
        public void setTrainingStartTime(OffsetDateTime trainingStartTime) { this.trainingStartTime = trainingStartTime; }
        public OffsetDateTime getTrainingEndTime() { return trainingEndTime; }
        public void setTrainingEndTime(OffsetDateTime trainingEndTime) { this.trainingEndTime = trainingEndTime; }
        public Boolean getSuccess() { return success; }
        public void setSuccess(Boolean success) { this.success = success; }
        public String getNewModelVersion() { return newModelVersion; }
        public void setNewModelVersion(String newModelVersion) { this.newModelVersion = newModelVersion; }
        public Double getTrainingAccuracy() { return trainingAccuracy; }
        public void setTrainingAccuracy(Double trainingAccuracy) { this.trainingAccuracy = trainingAccuracy; }
        public Double getValidationAccuracy() { return validationAccuracy; }
        public void setValidationAccuracy(Double validationAccuracy) { this.validationAccuracy = validationAccuracy; }
        public Double getTrainingLoss() { return trainingLoss; }
        public void setTrainingLoss(Double trainingLoss) { this.trainingLoss = trainingLoss; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    /**
     * 灌溉推荐参数类
     */
    class IrrigationRecommendation {
        private String deviceUid;
        private Boolean recommendIrrigation;
        private Integer recommendedDuration;
        private Double recommendedIntensity;
        private String reason;
        private Double confidence;
        private String strategy;
        private OffsetDateTime timestamp;

        public IrrigationRecommendation() {}

        public String getDeviceUid() { return deviceUid; }
        public void setDeviceUid(String deviceUid) { this.deviceUid = deviceUid; }
        public Boolean getRecommendIrrigation() { return recommendIrrigation; }
        public void setRecommendIrrigation(Boolean recommendIrrigation) { this.recommendIrrigation = recommendIrrigation; }
        public Integer getRecommendedDuration() { return recommendedDuration; }
        public void setRecommendedDuration(Integer recommendedDuration) { this.recommendedDuration = recommendedDuration; }
        public Double getRecommendedIntensity() { return recommendedIntensity; }
        public void setRecommendedIntensity(Double recommendedIntensity) { this.recommendedIntensity = recommendedIntensity; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public Double getConfidence() { return confidence; }
        public void setConfidence(Double confidence) { this.confidence = confidence; }
        public String getStrategy() { return strategy; }
        public void setStrategy(String strategy) { this.strategy = strategy; }
        public OffsetDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(OffsetDateTime timestamp) { this.timestamp = timestamp; }

        // Backward compatibility aliases
        public Integer getDuration() { return getRecommendedDuration(); }
        public void setDuration(Integer duration) { setRecommendedDuration(duration); }
        public Double getIntensity() { return getRecommendedIntensity(); }
        public void setIntensity(Double intensity) { setRecommendedIntensity(intensity); }
    }
}