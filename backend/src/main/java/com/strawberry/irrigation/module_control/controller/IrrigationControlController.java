package com.strawberry.irrigation.module_control.controller;

import com.strawberry.irrigation.common.response.Result;
import com.strawberry.irrigation.module_control.entity.IrrigationCommand;
import com.strawberry.irrigation.module_control.service.IrrigationCommandService;
import com.strawberry.irrigation.module_control.service.AIDecisionService;
import com.strawberry.irrigation.module_control.service.IrrigationStrategyService;
import com.strawberry.irrigation.module_control.dto.request.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * 灌溉控制API控制器
 * 提供灌溉命令管理、AI决策和策略配置的REST接口
 * 
 * 端点前缀：/api/irrigation
 * 功能：替代原有的设备命令接口，提供更智能的灌溉控制功能
 */
@Slf4j
@RestController
@RequestMapping("/api/irrigation")
@RequiredArgsConstructor
public class IrrigationControlController {

    private final IrrigationCommandService irrigationCommandService;
    private final AIDecisionService aiDecisionService;
    private final IrrigationStrategyService strategyService;

    // ==================== 灌溉命令管理接口 ====================

    /**
     * 创建手动灌溉命令
     * POST /api/irrigation/commands/manual
     */
    @PostMapping("/commands/manual")
    public Result<IrrigationCommand> createManualCommand(
            @Valid @RequestBody CreateManualCommandRequest request) {
        log.info("创建手动灌溉命令 - 设备: {}, 用户: {}", request.getDeviceUid(), request.getUserId());
        
        IrrigationCommand command = irrigationCommandService.createManualCommand(
            request.getDeviceUid(),
            request.getCommandType(),
            request.getPayload(),
            request.getUserId()
        );
        
        return Result.success(command);
    }

    /**
     * 创建AI驱动灌溉命令
     * POST /api/irrigation/commands/ai
     */
    @PostMapping("/commands/ai")
    public Result<IrrigationCommand> createAICommand(
            @Valid @RequestBody CreateAICommandRequest request) {
        log.info("创建AI灌溉命令 - 设备: {}, AI类型: {}", request.getDeviceUid(), request.getAiDecisionType());
        
        // 将SensorData转换为Map
        Map<String, Object> sensorDataMap = null;
        if (request.getSensorData() != null) {
            sensorDataMap = convertSensorDataToMap(request.getSensorData());
        }
        
        IrrigationCommand command;
        if (sensorDataMap != null && !sensorDataMap.isEmpty()) {
            command = irrigationCommandService.createAICommand(
                request.getDeviceUid(),
                request.getAiDecisionType(),
                request.getUserId(),
                sensorDataMap
            );
        } else {
            command = irrigationCommandService.createAICommand(
                request.getDeviceUid(),
                request.getAiDecisionType(),
                request.getUserId()
            );
        }
        
        if (command == null) {
            return Result.success(0, "AI决策不建议当前灌溉", null);
        }
        
        return Result.success(command);
    }

    /**
     * 创建紧急停止命令
     * POST /api/irrigation/commands/emergency-stop
     */
    @PostMapping("/commands/emergency-stop")
    public Result<IrrigationCommand> createEmergencyStopCommand(
            @Valid @RequestBody EmergencyStopRequest request) {
        log.warn("创建紧急停止命令 - 设备: {}, 原因: {}", request.getDeviceUid(), request.getReason());
        
        IrrigationCommand command = irrigationCommandService.createEmergencyStopCommand(
            request.getDeviceUid(),
            request.getReason(),
            request.getUserId()
        );
        
        return Result.success(command);
    }

    /**
     * 获取命令详情
     * GET /api/irrigation/commands/{commandId}
     */
    @GetMapping("/commands/{commandId}")
    public Result<IrrigationCommand> getCommandById(@PathVariable Long commandId) {
        // 这里需要在IrrigationCommandService中添加getById方法
        log.info("获取命令详情 - ID: {}", commandId);
        return Result.success(0, "功能开发中", null);
    }

    /**
     * 更新命令状态
     * PUT /api/irrigation/commands/{commandId}/status
     */
    @PutMapping("/commands/{commandId}/status")
    public Result<Void> updateCommandStatus(
            @PathVariable Long commandId,
            @Valid @RequestBody UpdateCommandStatusRequest request) {
        log.info("更新命令状态 - ID: {}, 状态: {}", commandId, request.getStatus());
        
        irrigationCommandService.updateCommandStatus(
            commandId,
            request.getStatus(),
            request.getResultMessage()
        );
        
        return Result.success();
    }

    /**
     * 取消命令
     * POST /api/irrigation/commands/{commandId}/cancel
     */
    @PostMapping("/commands/{commandId}/cancel")
    public Result<Void> cancelCommand(
            @PathVariable Long commandId,
            @Valid @RequestBody CancelCommandRequest request) {
        log.info("取消命令 - ID: {}, 原因: {}", commandId, request.getReason());
        
        irrigationCommandService.cancelCommand(commandId, request.getReason());
        return Result.success();
    }

    /**
     * 重试命令
     * POST /api/irrigation/commands/{commandId}/retry
     */
    @PostMapping("/commands/{commandId}/retry")
    public Result<Void> retryCommand(@PathVariable Long commandId) {
        log.info("重试命令 - ID: {}", commandId);
        
        irrigationCommandService.retryCommand(commandId);
        return Result.success();
    }

    /**
     * 获取设备命令历史
     * GET /api/irrigation/devices/{deviceUid}/commands
     */
    @GetMapping("/devices/{deviceUid}/commands")
    public Result<List<IrrigationCommand>> getCommandHistory(
            @PathVariable String deviceUid,
            @RequestParam(defaultValue = "50") int limit) {
        log.info("获取设备命令历史 - 设备: {}, 限制: {}", deviceUid, limit);
        
        List<IrrigationCommand> commands = irrigationCommandService.getCommandHistory(deviceUid, limit);
        return Result.success(commands);
    }

    /**
     * 获取命令统计信息
     * GET /api/irrigation/devices/{deviceUid}/statistics
     */
    @GetMapping("/devices/{deviceUid}/statistics")
    public Result<Map<String, Object>> getCommandStatistics(
            @PathVariable String deviceUid,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        log.info("获取命令统计 - 设备: {}", deviceUid);
        
        OffsetDateTime start = startTime != null ? OffsetDateTime.parse(startTime) : OffsetDateTime.now().minusDays(7);
        OffsetDateTime end = endTime != null ? OffsetDateTime.parse(endTime) : OffsetDateTime.now();
        
        Map<String, Object> stats = irrigationCommandService.getCommandStatistics(deviceUid, start, end);
        return Result.success(stats);
    }

    // ==================== AI决策接口 ====================

    /**
     * 获取AI灌溉建议
     * POST /api/irrigation/ai/recommendation
     */
    @PostMapping("/ai/recommendation")
    public Result<AIDecisionService.IrrigationRecommendation> getIrrigationRecommendation(
            @Valid @RequestBody AIRecommendationRequest request) {
        log.info("获取AI灌溉建议 - 设备: {}, 策略: {}", request.getDeviceUid(), request.getStrategy());
        
        // 将SensorData转换为Map
        Map<String, Object> sensorDataMap = null;
        if (request.getSensorData() != null) {
            sensorDataMap = convertSensorDataToMap(request.getSensorData());
        }
        
        AIDecisionService.IrrigationRecommendation recommendation = 
            aiDecisionService.getIrrigationRecommendation(request.getDeviceUid(), request.getStrategy(), sensorDataMap);
        
        return Result.success(recommendation);
    }
    
    /**
     * 将SensorData对象转换为Map
     */
    private Map<String, Object> convertSensorDataToMap(com.strawberry.irrigation.module_control.dto.common.SensorData sensorData) {
        Map<String, Object> dataMap = new HashMap<>();
        if (sensorData.getSoilMoisture() != null) {
            dataMap.put("soilMoisture", sensorData.getSoilMoisture());
        }
        if (sensorData.getTemperature() != null) {
            dataMap.put("temperature", sensorData.getTemperature());
        }
        if (sensorData.getHumidity() != null) {
            dataMap.put("humidity", sensorData.getHumidity());
        }
        if (sensorData.getLightIntensity() != null) {
            dataMap.put("lightIntensity", sensorData.getLightIntensity());
        }
        if (sensorData.getSoilPh() != null) {
            dataMap.put("soilPh", sensorData.getSoilPh());
        }
        if (sensorData.getSoilConductivity() != null) {
            dataMap.put("soilConductivity", sensorData.getSoilConductivity());
        }
        if (sensorData.getWindSpeed() != null) {
            dataMap.put("windSpeed", sensorData.getWindSpeed());
        }
        if (sensorData.getAtmosphericPressure() != null) {
            dataMap.put("atmosphericPressure", sensorData.getAtmosphericPressure());
        }
        if (sensorData.getAdditionalData() != null) {
            dataMap.put("additionalData", sensorData.getAdditionalData());
        }
        if (sensorData.getTimestamp() != null) {
            dataMap.put("timestamp", sensorData.getTimestamp());
        }
        if (sensorData.getDataQuality() != null) {
            dataMap.put("dataQuality", sensorData.getDataQuality());
        }
        return dataMap;
    }

    /**
     * 处理ESP32 AI请求
     * POST /api/irrigation/ai/esp32
     */
    @PostMapping("/ai/esp32")
    public Result<AIDecisionService.ESP32AIResponse> processESP32AIRequest(
            @Valid @RequestBody Map<String, Object> requestData) {
        String deviceUid = (String) requestData.get("deviceUid");
        log.info("处理ESP32 AI请求 - 设备: {}", deviceUid);
        
        AIDecisionService.ESP32AIResponse response = aiDecisionService.processESP32AIRequest(requestData);
        return Result.success(response);
    }

    /**
     * 更新AI决策反馈
     * PUT /api/irrigation/ai/decisions/{logId}/feedback
     */
    @PutMapping("/ai/decisions/{logId}/feedback")
    public Result<Void> updateDecisionFeedback(
            @PathVariable Long logId,
            @Valid @RequestBody AIFeedbackRequest request) {
        log.info("更新AI决策反馈 - 日志ID: {}, 反馈: {}", logId, request.getFeedback());
        
        aiDecisionService.updateDecisionFeedback(logId, request.getFeedback(), request.getExecutionResult());
        return Result.success();
    }

    /**
     * 获取AI模型性能
     * GET /api/irrigation/ai/models/{modelVersion}/performance
     */
    @GetMapping("/ai/models/{modelVersion}/performance")
    public Result<AIDecisionService.AIModelPerformance> getModelPerformance(
            @PathVariable String modelVersion,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        log.info("获取AI模型性能 - 模型: {}", modelVersion);
        
        OffsetDateTime start = startTime != null ? OffsetDateTime.parse(startTime) : OffsetDateTime.now().minusDays(30);
        OffsetDateTime end = endTime != null ? OffsetDateTime.parse(endTime) : OffsetDateTime.now();
        
        AIDecisionService.AIModelPerformance performance = 
            aiDecisionService.getModelPerformance(modelVersion, start, end);
        
        return Result.success(performance);
    }

    // ==================== 策略管理接口 ====================

    /**
     * 创建灌溉策略
     * POST /api/irrigation/strategies
     */
    @PostMapping("/strategies")
    public Result<Object> createStrategy(@Valid @RequestBody CreateStrategyRequest request) {
        log.info("创建灌溉策略 - 名称: {}, 类型: {}", request.getStrategyName(), request.getStrategyType());
        
        // 调用策略服务创建策略
        // Object strategy = strategyService.createStrategy(request);
        return Result.success(0, "策略创建功能开发中", null);
    }

    /**
     * 获取设备最佳策略
     * GET /api/irrigation/devices/{deviceUid}/best-strategy
     */
    @GetMapping("/devices/{deviceUid}/best-strategy")
    public Result<Object> getBestStrategy(
            @PathVariable String deviceUid,
            @RequestParam(required = false) String strategyType) {
        log.info("获取设备最佳策略 - 设备: {}, 类型: {}", deviceUid, strategyType);
        
        Object strategy = strategyService.getBestStrategyForDevice(deviceUid, strategyType);
        return Result.success(strategy);
    }
}