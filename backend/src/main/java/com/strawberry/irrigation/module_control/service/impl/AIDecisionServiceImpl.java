package com.strawberry.irrigation.module_control.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.irrigation.module_control.entity.AIDecisionLog;
import com.strawberry.irrigation.module_control.dao.AIDecisionLogMapper;
import com.strawberry.irrigation.module_control.service.AIDecisionService;
import com.strawberry.irrigation.module_control.service.IrrigationStrategyService;
import com.strawberry.irrigation.module_device.service.DeviceService;
import com.strawberry.irrigation.module_device.dto.DeviceResponse;
import com.strawberry.irrigation.common.exception.BusinessException;
import com.strawberry.irrigation.common.enums.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.OffsetDateTime;
import java.util.*;

/**
 * AI决策服务实现类
 * 支持Edge AI、Weather AI、混合AI决策和ESP32小模型交互
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AIDecisionServiceImpl implements AIDecisionService {

    private final AIDecisionLogMapper aiDecisionLogMapper;
    private final IrrigationStrategyService strategyService;
    private final DeviceService deviceService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    // 通过配置或环境变量注入，避免在代码库中暴露私有地址或密钥
    @Value("${gateway.esp32.url:http://localhost:8080}")
    private String esp32GatewayUrl;

    @Value("${gateway.esp32.auth.type:none}")
    private String esp32AuthType;

    @Value("${gateway.esp32.auth.token:}")
    private String esp32AuthToken;

    @Value("${gateway.esp32.auth.username:}")
    private String esp32AuthUsername;

    @Value("${gateway.esp32.auth.password:}")
    private String esp32AuthPassword;

    @Value("${gateway.esp32.simulate.enabled:false}")
    private boolean esp32SimulateEnabled;

    @Value("${weather.api.url:https://api.openweathermap.org/data/2.5/weather}")
    private String weatherApiUrl;

    @Value("${weather.api.key:}")
    private String weatherApiKey;

    @Override
    public AIDecisionResult makeDecision(String deviceUid, String decisionType, Map<String, Object> data) {
        if (decisionType == null) {
            return makeRuleBasedDecision(deviceUid, data == null ? new HashMap<>() : data);
        }
        String type = decisionType.trim().toUpperCase();
        switch (type) {
            case "EDGE_AI":
                return makeEdgeAIDecision(deviceUid, data == null ? new HashMap<>() : data);
            case "WEATHER_AI":
                return makeWeatherAIDecision(deviceUid, data == null ? new HashMap<>() : data);
            case "HYBRID_AI":
                return makeHybridAIDecision(deviceUid, data == null ? new HashMap<>() : data);
            case "RULE_BASED":
            default:
                return makeRuleBasedDecision(deviceUid, data == null ? new HashMap<>() : data);
        }
    }

    @Override
    @Transactional
    public AIDecisionResult makeEdgeAIDecision(String deviceUid, Map<String, Object> sensorData) {
        log.info("执行Edge AI决策 - 设备: {}", deviceUid);
        
        try {
            // 获取设备的Edge AI策略
            var strategy = strategyService.getBestStrategyForDevice(deviceUid, "EDGE_AI");
            if (strategy == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "未找到Edge AI策略");
            }
            
            // 若开启模拟模式，直接返回模拟推理结果
            if (esp32SimulateEnabled) {
                log.warn("ESP32推理处于模拟模式，未调用外部网关");
                AIDecisionResult simulated = simulateEdgeAIDecision(sensorData);
                logAIDecision(deviceUid, "EDGE_AI", sensorData, simulated, null, null);
                return simulated;
            }

            // 准备ESP32 AI请求数据
            Map<String, Object> aiRequest = new HashMap<>();
            aiRequest.put("deviceUid", deviceUid);
            aiRequest.put("sensorData", sensorData);
            aiRequest.put("modelVersion", strategy.getAiModelVersion());
            aiRequest.put("timestamp", OffsetDateTime.now().toString());

            // 构建请求头，添加鉴权（可选）
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String authType = esp32AuthType == null ? "none" : esp32AuthType.trim().toLowerCase();
            if ("bearer".equals(authType) && esp32AuthToken != null && !esp32AuthToken.isBlank()) {
                headers.setBearerAuth(esp32AuthToken);
            } else if ("basic".equals(authType) && esp32AuthUsername != null && esp32AuthPassword != null
                    && !esp32AuthUsername.isBlank() && !esp32AuthPassword.isBlank()) {
                headers.setBasicAuth(esp32AuthUsername, esp32AuthPassword);
            }

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(aiRequest, headers);

            ESP32AIResponse esp32Response;
            try {
                esp32Response = restTemplate.postForObject(
                        esp32GatewayUrl + "/api/ai/inference", request, ESP32AIResponse.class);
            } catch (HttpClientErrorException e) {
                // 针对 401 未授权：若启用模拟，则使用模拟结果；否则抛业务异常
                if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                    log.warn("ESP32网关返回401未授权。authType={}, 使用模拟:{}", authType, esp32SimulateEnabled);
                    if (esp32SimulateEnabled) {
                        AIDecisionResult simulated = simulateEdgeAIDecision(sensorData);
                        logAIDecision(deviceUid, "EDGE_AI", sensorData, simulated, null, null);
                        return simulated;
                    }
                    throw new BusinessException(ErrorCode.EXTERNAL_SERVICE_ERROR, "ESP32网关未授权(401)");
                }
                throw e;
            }

            if (esp32Response == null) {
                throw new BusinessException(ErrorCode.EXTERNAL_SERVICE_ERROR, "ESP32 AI推理失败");
            }
            
            // 构建AI决策结果
            AIDecisionResult result = new AIDecisionResult();
            result.setRecommendIrrigation(esp32Response.isRecommendIrrigation());
            result.setConfidence(esp32Response.getConfidence());
            result.setRecommendedDuration(esp32Response.getRecommendedDuration());
            result.setRecommendedIntensity(esp32Response.getRecommendedIntensity());
            result.setReason(esp32Response.getReason());
            result.setModelVersion(esp32Response.getModelVersion());
            result.setProcessingTimeMs(esp32Response.getProcessingTimeMs());
            
            // 记录AI决策日志
            logAIDecision(deviceUid, "EDGE_AI", sensorData, result, null, null);
            
            log.info("Edge AI决策完成 - 设备: {}, 建议灌溉: {}, 置信度: {}", 
                deviceUid, result.isRecommendIrrigation(), result.getConfidence());
            
            return result;
            
        } catch (Exception e) {
            log.error("Edge AI决策失败: {}", e.getMessage(), e);
            
            // 记录失败日志
            AIDecisionResult failResult = new AIDecisionResult();
            failResult.setRecommendIrrigation(false);
            failResult.setConfidence(0.0);
            failResult.setReason("AI决策失败: " + e.getMessage());
            
            logAIDecision(deviceUid, "EDGE_AI", sensorData, failResult, null, null);
            
            throw new BusinessException(ErrorCode.AI_DECISION_ERROR, "Edge AI决策失败: " + e.getMessage());
        }
    }

    // 简单的模拟 Edge AI 推理逻辑（开发/故障回退）
    private AIDecisionResult simulateEdgeAIDecision(Map<String, Object> sensorData) {
        Double soilMoisture = sensorData == null ? null : toDouble(sensorData.get("soilMoisture"));
        Double temperature = sensorData == null ? null : toDouble(sensorData.get("temperature"));
        Double humidity = sensorData == null ? null : toDouble(sensorData.get("humidity"));

        boolean irrigate = soilMoisture != null && soilMoisture < 30.0
                && temperature != null && temperature > 20.0
                && (humidity == null || humidity < 70.0);

        AIDecisionResult r = new AIDecisionResult();
        r.setRecommendIrrigation(irrigate);
        r.setConfidence(0.75);
        r.setRecommendedDuration(irrigate ? 12 : 0);
        r.setRecommendedIntensity(irrigate ? 0.6 : 0.0);
        r.setReason("模拟Edge AI: 基于传感器阈值");
        r.setModelVersion("edge_ai_simulated");
        r.setProcessingTimeMs(15L);
        return r;
    }

    private Double toDouble(Object v) {
        if (v == null) return null;
        if (v instanceof Double d) return d;
        if (v instanceof Number n) return n.doubleValue();
        try { return Double.parseDouble(v.toString()); } catch (Exception e) { return null; }
    }

    @Override
    @Transactional
    public AIDecisionResult makeWeatherAIDecision(String deviceUid, Map<String, Object> contextData) {
        log.info("执行Weather AI决策 - 设备: {}", deviceUid);
        
        try {
            // 获取天气数据
            Map<String, Object> weatherData = fetchWeatherData(deviceUid);
            
            // 获取Weather AI策略
            var strategy = strategyService.getBestStrategyForDevice(deviceUid, "WEATHER_AI");
            if (strategy == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "未找到Weather AI策略");
            }
            
            // Weather AI决策逻辑
            AIDecisionResult result = processWeatherAIDecision(weatherData, strategy, contextData);
            
            // 记录AI决策日志
            logAIDecision(deviceUid, "WEATHER_AI", contextData, result, weatherData, null);
            
            log.info("Weather AI决策完成 - 设备: {}, 建议灌溉: {}, 置信度: {}", 
                deviceUid, result.isRecommendIrrigation(), result.getConfidence());
            
            return result;
            
        } catch (Exception e) {
            log.error("Weather AI决策失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.AI_DECISION_ERROR, "Weather AI决策失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public AIDecisionResult makeHybridAIDecision(String deviceUid, Map<String, Object> allData) {
        log.info("执行混合AI决策 - 设备: {}", deviceUid);
        
        try {
            // 分别获取Edge AI和Weather AI决策
            Map<String, Object> sensorData = (Map<String, Object>) allData.get("sensorData");
            Map<String, Object> contextData = (Map<String, Object>) allData.get("contextData");
            
            AIDecisionResult edgeResult = makeEdgeAIDecision(deviceUid, sensorData);
            AIDecisionResult weatherResult = makeWeatherAIDecision(deviceUid, contextData);
            
            // 混合决策逻辑
            AIDecisionResult hybridResult = combineAIDecisions(edgeResult, weatherResult);
            
            // 记录混合AI决策日志
            Map<String, Object> hybridData = new HashMap<>();
            hybridData.put("edgeResult", edgeResult);
            hybridData.put("weatherResult", weatherResult);
            hybridData.put("combinedLogic", "weighted_average");
            
            logAIDecision(deviceUid, "HYBRID_AI", allData, hybridResult, null, hybridData);
            
            log.info("混合AI决策完成 - 设备: {}, 建议灌溉: {}, 置信度: {}", 
                deviceUid, hybridResult.isRecommendIrrigation(), hybridResult.getConfidence());
            
            return hybridResult;
            
        } catch (Exception e) {
            log.error("混合AI决策失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.AI_DECISION_ERROR, "混合AI决策失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public AIDecisionResult makeRuleBasedDecision(String deviceUid, Map<String, Object> data) {
        log.info("执行规则决策 - 设备: {}", deviceUid);
        
        try {
            // 获取规则策略
            var strategy = strategyService.getBestStrategyForDevice(deviceUid, "RULE_BASED");
            if (strategy == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "未找到规则策略");
            }
            
            // 规则决策逻辑
            AIDecisionResult result = processRuleBasedDecision(data, strategy);
            
            // 记录决策日志
            logAIDecision(deviceUid, "RULE_BASED", data, result, null, null);
            
            log.info("规则决策完成 - 设备: {}, 建议灌溉: {}", deviceUid, result.isRecommendIrrigation());
            
            return result;
            
        } catch (Exception e) {
            log.error("规则决策失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.AI_DECISION_ERROR, "规则决策失败: " + e.getMessage());
        }
    }

    @Override
    public ESP32AIResponse processESP32AIRequest(Map<String, Object> requestData) {
        log.info("处理ESP32 AI请求");
        
        try {
            String deviceUid = (String) requestData.get("deviceUid");
            Map<String, Object> sensorData = (Map<String, Object>) requestData.get("sensorData");
            
            // 调用Edge AI决策
            AIDecisionResult decision = makeEdgeAIDecision(deviceUid, sensorData);
            
            // 构建ESP32响应
            ESP32AIResponse response = new ESP32AIResponse();
            response.setRecommendIrrigation(decision.isRecommendIrrigation());
            response.setConfidence(decision.getConfidence());
            response.setRecommendedDuration(decision.getRecommendedDuration());
            response.setRecommendedIntensity(decision.getRecommendedIntensity());
            response.setReason(decision.getReason());
            response.setModelVersion(decision.getModelVersion());
            response.setProcessingTimeMs(decision.getProcessingTimeMs());
            response.setTimestamp(OffsetDateTime.now());
            
            return response;
            
        } catch (Exception e) {
            log.error("处理ESP32 AI请求失败: {}", e.getMessage(), e);
            
            ESP32AIResponse errorResponse = new ESP32AIResponse();
            errorResponse.setRecommendIrrigation(false);
            errorResponse.setConfidence(0.0);
            errorResponse.setReason("AI处理失败: " + e.getMessage());
            errorResponse.setTimestamp(OffsetDateTime.now());
            
            return errorResponse;
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logAIDecision(String deviceUid, String decisionType, Map<String, Object> inputData, 
                             AIDecisionResult result, Map<String, Object> weatherData, 
                             Map<String, Object> historyData) {
        AIDecisionLog log = new AIDecisionLog();
        // 填充设备ID，满足 ai_decision_logs.device_id NOT NULL
        log.setDeviceId(getDeviceIdOrThrow(deviceUid));
        log.setDeviceUid(deviceUid);
        log.setDecisionType(decisionType);
        log.setInputData(toJson(inputData));
        Map<String, Object> decisionResultJson = new HashMap<>();
        decisionResultJson.put("irrigate", result.isRecommendIrrigation());
        // recommended_duration 仅在 >0 时持久化，否则置为 null 以满足 CHECK 约束
        Integer recDuration = result.getRecommendedDuration();
        decisionResultJson.put("recommendedDuration", recDuration != null && recDuration > 0 ? recDuration : null);
        decisionResultJson.put("recommendedIntensity", result.getRecommendedIntensity());
        decisionResultJson.put("reason", result.getReason());
        log.setDecisionResult(toJson(decisionResultJson));
        log.setConfidenceScore(result.getConfidence());
        log.setRecommendedDuration(recDuration != null && recDuration > 0 ? recDuration : null);
        log.setRecommendedIntensity(result.getRecommendedIntensity());
        log.setDecisionReason(result.getReason());
        log.setModelVersion(result.getModelVersion());
        log.setProcessingTimeMs(result.getProcessingTimeMs());
        log.setSensorSnapshot(toJson(inputData));
        log.setWeatherSnapshot(toJson(weatherData));
        log.setHistorySummary(toJson(historyData));
        log.setCreatedAt(OffsetDateTime.now());
        log.setEnvironmentContext(getCurrentEnvironmentContext());

        aiDecisionLogMapper.insert(log);
    }

    @Override
    public void updateDecisionFeedback(Long logId, String feedback, String executionResult) {
        AIDecisionLog log = aiDecisionLogMapper.selectById(logId);
        if (log != null) {
            log.setUserFeedback(feedback);
            log.setExecutionResult(executionResult);
            log.setUpdatedAt(OffsetDateTime.now());
            aiDecisionLogMapper.updateById(log);
        }
    }

    @Override
    public List<AIDecisionLog> getDecisionHistory(String deviceUid, String decisionType, 
                                                 OffsetDateTime startTime, OffsetDateTime endTime) {
        LambdaQueryWrapper<AIDecisionLog> qw = Wrappers.lambdaQuery();
        qw.eq(AIDecisionLog::getDeviceUid, deviceUid)
          .eq(AIDecisionLog::getDecisionType, decisionType)
          .between(AIDecisionLog::getCreatedAt, startTime, endTime)
          .orderByDesc(AIDecisionLog::getCreatedAt);
        return aiDecisionLogMapper.selectList(qw);
    }

    @Override
    public AIModelPerformance getModelPerformance(String modelVersion, OffsetDateTime startTime, OffsetDateTime endTime) {
        LambdaQueryWrapper<AIDecisionLog> qw = Wrappers.lambdaQuery();
        qw.eq(AIDecisionLog::getModelVersion, modelVersion)
          .between(AIDecisionLog::getCreatedAt, startTime, endTime);
        List<AIDecisionLog> logs = aiDecisionLogMapper.selectList(qw);

        AIModelPerformance performance = new AIModelPerformance();
        performance.setModelVersion(modelVersion);

        if (logs == null || logs.isEmpty()) {
            performance.setTotalDecisions(0);
            performance.setAverageConfidence(0.0);
            performance.setAverageProcessingTimeMs(0L);
            performance.setAccuracyRate(0.0);
            return performance;
        }

        int total = logs.size();
        double avgConfidence = logs.stream()
                .map(AIDecisionLog::getConfidenceScore)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average().orElse(0.0);
        long avgProc = Math.round(
                logs.stream()
                    .map(AIDecisionLog::getProcessingTimeMs)
                    .filter(Objects::nonNull)
                    .mapToDouble(Long::doubleValue)
                    .average().orElse(0.0)
        );
        long accepted = logs.stream()
                .map(AIDecisionLog::getUserAccepted)
                .filter(Boolean.TRUE::equals)
                .count();
        double accuracy = total > 0 ? (accepted / (double) total) : 0.0;

        performance.setTotalDecisions(total);
        performance.setAverageConfidence(avgConfidence);
        performance.setAverageProcessingTimeMs(avgProc);
        performance.setAccuracyRate(accuracy);
        return performance;
    }

    @Override
    public AITrainingResult trainModel(String modelType, Map<String, Object> trainingConfig) {
        log.info("开始训练AI模型 - 类型: {}", modelType);
        
        // 这里应该实现实际的模型训练逻辑
        // 目前返回模拟结果
        AITrainingResult result = new AITrainingResult();
        result.setModelType(modelType);
        result.setTrainingStartTime(OffsetDateTime.now());
        result.setTrainingEndTime(OffsetDateTime.now().plusMinutes(30));
        result.setSuccess(true);
        result.setNewModelVersion("v" + System.currentTimeMillis());
        result.setTrainingAccuracy(0.85);
        result.setValidationAccuracy(0.82);
        result.setTrainingLoss(0.15);
        result.setMessage("模型训练完成");
        
        return result;
    }

    @Override
    public IrrigationRecommendation getIrrigationRecommendation(String deviceUid, String strategy, Map<String, Object> sensorData) {
        log.info("获取灌溉建议 - 设备: {}, 策略: {}", deviceUid, strategy);
        
        try {
            // 根据策略类型调用相应的AI决策
            AIDecisionResult decision;
            
            // 合并传感器数据和上下文数据
            Map<String, Object> contextData = getCurrentContextData(deviceUid);
            if (sensorData != null && !sensorData.isEmpty()) {
                contextData.putAll(sensorData);
            }
            
            switch (strategy.toUpperCase()) {
                case "EDGE_AI":
                    decision = makeEdgeAIDecision(deviceUid, contextData);
                    break;
                case "WEATHER_AI":
                    decision = makeWeatherAIDecision(deviceUid, contextData);
                    break;
                case "HYBRID_AI":
                    decision = makeHybridAIDecision(deviceUid, contextData);
                    break;
                default:
                    decision = makeRuleBasedDecision(deviceUid, contextData);
            }
            
            // 构建灌溉建议
            IrrigationRecommendation recommendation = new IrrigationRecommendation();
            recommendation.setDeviceUid(deviceUid);
            recommendation.setRecommendIrrigation(decision.isRecommendIrrigation());
            recommendation.setConfidence(decision.getConfidence());
            recommendation.setRecommendedDuration(decision.getRecommendedDuration());
            recommendation.setRecommendedIntensity(decision.getRecommendedIntensity());
            recommendation.setReason(decision.getReason());
            recommendation.setStrategy(strategy);
            recommendation.setTimestamp(OffsetDateTime.now());
            
            return recommendation;
            
        } catch (Exception e) {
            log.error("获取灌溉建议失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.AI_DECISION_ERROR, "获取灌溉建议失败: " + e.getMessage());
        }
    }

    // 私有辅助方法

    private Map<String, Object> fetchWeatherData(String deviceUid) {
        // 实现天气数据获取逻辑
        // 这里应该根据设备位置调用天气API
        Map<String, Object> weatherData = new HashMap<>();
        weatherData.put("temperature", 25.0);
        weatherData.put("humidity", 60.0);
        weatherData.put("precipitation", 0.0);
        weatherData.put("windSpeed", 5.0);
        weatherData.put("forecast", "sunny");
        return weatherData;
    }

    private AIDecisionResult processWeatherAIDecision(Map<String, Object> weatherData, 
                                                     Object strategy, Map<String, Object> contextData) {
        // 实现Weather AI决策逻辑
        AIDecisionResult result = new AIDecisionResult();
        
        double temperature = (Double) weatherData.get("temperature");
        double humidity = (Double) weatherData.get("humidity");
        double precipitation = (Double) weatherData.get("precipitation");
        
        // 简单的天气决策规则
        boolean shouldIrrigate = precipitation < 1.0 && temperature > 20.0 && humidity < 70.0;
        
        result.setRecommendIrrigation(shouldIrrigate);
        result.setConfidence(0.8);
        result.setRecommendedDuration(shouldIrrigate ? 15 : 0);
        result.setRecommendedIntensity(shouldIrrigate ? 0.7 : 0.0);
        result.setReason(String.format("天气条件: 温度%.1f°C, 湿度%.1f%%, 降水%.1fmm", 
            temperature, humidity, precipitation));
        result.setModelVersion("weather_ai_v1.0");
        result.setProcessingTimeMs(50L);
        
        return result;
    }

    private AIDecisionResult combineAIDecisions(AIDecisionResult edgeResult, AIDecisionResult weatherResult) {
        AIDecisionResult combined = new AIDecisionResult();
        
        // 加权平均置信度
        double combinedConfidence = (edgeResult.getConfidence() * 0.6 + weatherResult.getConfidence() * 0.4);
        
        // 如果两个AI都建议灌溉，则建议灌溉
        boolean shouldIrrigate = edgeResult.isRecommendIrrigation() && weatherResult.isRecommendIrrigation();
        
        combined.setRecommendIrrigation(shouldIrrigate);
        combined.setConfidence(combinedConfidence);
        combined.setRecommendedDuration(shouldIrrigate ? 
            Math.max(edgeResult.getRecommendedDuration(), weatherResult.getRecommendedDuration()) : 0);
        combined.setRecommendedIntensity(shouldIrrigate ? 
            (edgeResult.getRecommendedIntensity() + weatherResult.getRecommendedIntensity()) / 2 : 0.0);
        combined.setReason(String.format("混合决策: Edge AI(%s), Weather AI(%s)", 
            edgeResult.getReason(), weatherResult.getReason()));
        combined.setModelVersion("hybrid_ai_v1.0");
        combined.setProcessingTimeMs(edgeResult.getProcessingTimeMs() + weatherResult.getProcessingTimeMs());
        
        return combined;
    }

    private AIDecisionResult processRuleBasedDecision(Map<String, Object> data, Object strategy) {
        // 实现规则决策逻辑
        AIDecisionResult result = new AIDecisionResult();
        
        // 简单的规则决策示例
        Double soilMoisture = (Double) data.get("soilMoisture");
        Double temperature = (Double) data.get("temperature");
        
        boolean shouldIrrigate = soilMoisture != null && soilMoisture < 30.0 && 
                                temperature != null && temperature > 15.0;
        
        result.setRecommendIrrigation(shouldIrrigate);
        result.setConfidence(1.0); // 规则决策置信度为100%
        result.setRecommendedDuration(shouldIrrigate ? 10 : 0);
        result.setRecommendedIntensity(shouldIrrigate ? 0.5 : 0.0);
        result.setReason(String.format("规则决策: 土壤湿度%.1f%%, 温度%.1f°C", 
            soilMoisture != null ? soilMoisture : 0, temperature != null ? temperature : 0));
        result.setModelVersion("rule_based_v1.0");
        result.setProcessingTimeMs(10L);
        
        return result;
    }

    private Map<String, Object> getCurrentContextData(String deviceUid) {
        // 获取当前设备的上下文数据
        Map<String, Object> contextData = new HashMap<>();
        contextData.put("deviceUid", deviceUid);
        contextData.put("timestamp", OffsetDateTime.now().toString());
        // 这里应该从传感器数据服务获取实际数据
        contextData.put("soilMoisture", 25.0);
        contextData.put("temperature", 22.0);
        contextData.put("humidity", 65.0);
        return contextData;
    }

    private String getCurrentEnvironmentContext() {
        Map<String, Object> env = new HashMap<>();
        env.put("timestamp", OffsetDateTime.now().toString());
        env.put("serverLoad", "NORMAL");
        env.put("app", "backend");
        try {
            return objectMapper.writeValueAsString(env);
        } catch (JsonProcessingException e) {
            log.warn("环境上下文序列化失败: {}", e.getMessage());
            return "{}";
        }
    }

    private String toJson(Map<String, Object> map) {
        try {
            if (map == null || map.isEmpty()) {
                return "{}"; // 保证 input_data 为非空 JSON，满足 NOT NULL 约束
            }
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException e) {
            // 出现序列化问题时，记录错误并返回简化的占位 JSON
            log.warn("JSON序列化失败: {}", e.getMessage());
            return "{}";
        }
    }

    // 根据设备UID获取设备ID，未找到或异常时抛出业务异常
    private Long getDeviceIdOrThrow(String deviceUid) {
        try {
            DeviceResponse device = deviceService.getDeviceByUid(deviceUid);
            if (device == null || device.getId() == null) {
                throw new BusinessException(ErrorCode.PARAM_INVALID, "设备不存在或ID为空: " + deviceUid);
            }
            return device.getId();
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "查询设备失败: " + e.getMessage());
        }
    }
}