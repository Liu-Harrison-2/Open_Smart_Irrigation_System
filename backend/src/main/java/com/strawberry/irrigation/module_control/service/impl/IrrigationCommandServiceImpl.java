package com.strawberry.irrigation.module_control.service.impl;

import com.strawberry.irrigation.module_control.entity.IrrigationCommand;
import com.strawberry.irrigation.module_control.dao.IrrigationCommandMapper;
import com.strawberry.irrigation.module_control.service.IrrigationCommandService;
import com.strawberry.irrigation.module_control.service.AIDecisionService;
import com.strawberry.irrigation.module_control.service.MQTTCommandService;
import com.strawberry.irrigation.module_control.service.IrrigationStrategyService;
import com.strawberry.irrigation.module_device.service.DeviceService;
import com.strawberry.irrigation.module_device.dto.DeviceResponse;
import com.strawberry.irrigation.common.exception.BusinessException;
import com.strawberry.irrigation.common.enums.ErrorCode;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * 灌溉命令服务实现类
 * 负责灌溉命令的创建、执行、状态管理和AI决策集成
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IrrigationCommandServiceImpl implements IrrigationCommandService {

    private final IrrigationCommandMapper irrigationCommandMapper;
    private final AIDecisionService aiDecisionService;
    private final MQTTCommandService mqttCommandService;
    private final IrrigationStrategyService strategyService;
    private final DeviceService deviceService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public IrrigationCommand createManualCommand(String deviceUid, String commandType, 
                                               Map<String, Object> payload, Long userId) {
        log.info("创建手动灌溉命令 - 设备: {}, 命令类型: {}", deviceUid, commandType);
        
        IrrigationCommand command = new IrrigationCommand();
        command.setDeviceUid(deviceUid);
        // 通过 DeviceService 解析并填充设备ID，避免 device_id 为空
        command.setDeviceId(getDeviceIdOrThrow(deviceUid));
        // 规范化命令类型，匹配数据库 CHECK 约束允许值
        command.setCommandType(normalizeCommandType(commandType));
        command.setCommandPayload(serializePayload(payload));
        command.setStatus("PENDING");
        command.setRequestedBy(userId);
        command.setRequestedAt(OffsetDateTime.now());
        command.setAiDecisionType("MANUAL");
        command.setAiConfidence(1.0);
        command.setPriority(5);
        command.setIsTest(false);
        command.setRetryCount(0);
        command.setMaxRetryCount(3);
        command.setTimeoutSeconds(30);
        
        irrigationCommandMapper.insert(command);
        
        // 异步发送MQTT命令
        try {
            mqttCommandService.sendIrrigationCommand(command);
            updateCommandStatus(command.getId(), "SENT", "命令已发送到设备");
        } catch (Exception e) {
            log.error("发送MQTT命令失败: {}", e.getMessage(), e);
            updateCommandStatus(command.getId(), "FAILED", "MQTT发送失败: " + e.getMessage());
        }
        
        return command;
    }

    @Override
    @Transactional
    public IrrigationCommand createAICommand(String deviceUid, String aiDecisionType, Long userId) {
        log.info("创建AI驱动灌溉命令 - 设备: {}, AI决策类型: {}", deviceUid, aiDecisionType);
        
        try {
            // 获取AI决策结果
            AIDecisionService.AIDecisionResult aiResult = aiDecisionService.makeDecision(
                deviceUid, aiDecisionType, new HashMap<>());
            
            if (!aiResult.isRecommendIrrigation()) {
                log.info("AI决策不建议灌溉 - 设备: {}, 原因: {}", deviceUid, aiResult.getReason());
                return null;
            }
            
            // 创建AI命令
            IrrigationCommand command = new IrrigationCommand();
            command.setDeviceUid(deviceUid);
            // 通过 DeviceService 解析并填充设备ID，避免 device_id 为空
            command.setDeviceId(getDeviceIdOrThrow(deviceUid));
            command.setCommandType("START_IRRIGATION");
            
            Map<String, Object> payload = new HashMap<>();
            payload.put("duration", aiResult.getRecommendedDuration());
            payload.put("intensity", aiResult.getRecommendedIntensity());
            payload.put("aiReason", aiResult.getReason());
            command.setCommandPayload(serializePayload(payload));
            
            command.setStatus("PENDING");
            command.setRequestedBy(userId);
            command.setRequestedAt(OffsetDateTime.now());
            command.setAiDecisionType(aiDecisionType);
            command.setAiConfidence(aiResult.getConfidence());
            command.setPriority(aiResult.getConfidence() > 0.8 ? 2 : 5);
            command.setIsTest(false);
            command.setRetryCount(0);
            command.setMaxRetryCount(3);
            command.setTimeoutSeconds(60);
            
            irrigationCommandMapper.insert(command);
            
            // 异步发送MQTT命令
            try {
                mqttCommandService.sendIrrigationCommand(command);
                updateCommandStatus(command.getId(), "SENT", "AI命令已发送到设备");
            } catch (Exception e) {
                log.error("发送AI MQTT命令失败: {}", e.getMessage(), e);
                updateCommandStatus(command.getId(), "FAILED", "MQTT发送失败: " + e.getMessage());
            }
            
            return command;
            
        } catch (Exception e) {
            log.error("创建AI命令失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "AI决策失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public IrrigationCommand createAICommand(String deviceUid, String aiDecisionType, Long userId, Map<String, Object> sensorData) {
        log.info("创建AI驱动灌溉命令(含传感器数据) - 设备: {}, AI决策类型: {}", deviceUid, aiDecisionType);

        try {
            Map<String, Object> data = sensorData == null ? new HashMap<>() : sensorData;
            AIDecisionService.AIDecisionResult aiResult = aiDecisionService.makeDecision(
                deviceUid, aiDecisionType, data);

            if (!aiResult.isRecommendIrrigation()) {
                log.info("AI决策不建议灌溉 - 设备: {}, 原因: {}", deviceUid, aiResult.getReason());
                return null;
            }

            IrrigationCommand command = new IrrigationCommand();
            command.setDeviceUid(deviceUid);
            // 通过 DeviceService 解析并填充设备ID，避免 device_id 为空
            command.setDeviceId(getDeviceIdOrThrow(deviceUid));
            command.setCommandType("START_IRRIGATION");

            Map<String, Object> payload = new HashMap<>();
            payload.put("duration", aiResult.getRecommendedDuration());
            payload.put("intensity", aiResult.getRecommendedIntensity());
            payload.put("aiReason", aiResult.getReason());
            command.setCommandPayload(serializePayload(payload));

            command.setStatus("PENDING");
            command.setRequestedBy(userId);
            command.setRequestedAt(OffsetDateTime.now());
            command.setAiDecisionType(aiDecisionType);
            command.setAiConfidence(aiResult.getConfidence());
            command.setPriority(aiResult.getConfidence() > 0.8 ? 2 : 5);
            command.setIsTest(false);
            command.setRetryCount(0);
            command.setMaxRetryCount(3);
            command.setTimeoutSeconds(60);

            irrigationCommandMapper.insert(command);

            try {
                mqttCommandService.sendIrrigationCommand(command);
                updateCommandStatus(command.getId(), "SENT", "AI命令已发送到设备");
            } catch (Exception e) {
                log.error("发送AI MQTT命令失败: {}", e.getMessage(), e);
                updateCommandStatus(command.getId(), "FAILED", "MQTT发送失败: " + e.getMessage());
            }

            return command;

        } catch (Exception e) {
            log.error("创建AI命令失败: {}", e.getMessage(), e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "AI决策失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public IrrigationCommand createEmergencyStopCommand(String deviceUid, String reason, Long userId) {
        log.warn("创建紧急停止命令 - 设备: {}, 原因: {}", deviceUid, reason);
        
        IrrigationCommand command = new IrrigationCommand();
        command.setDeviceUid(deviceUid);
        // 通过 DeviceService 解析并填充设备ID，避免 device_id 为空
        command.setDeviceId(getDeviceIdOrThrow(deviceUid));
        command.setCommandType("EMERGENCY_STOP");
        
        Map<String, Object> payload = new HashMap<>();
        payload.put("reason", reason);
        payload.put("emergencyLevel", "HIGH");
        command.setCommandPayload(serializePayload(payload));
        
        command.setStatus("PENDING");
        command.setRequestedBy(userId);
        command.setRequestedAt(OffsetDateTime.now());
        // 紧急停止不属于AI决策，将类型标记为 MANUAL 以满足数据库约束
        command.setAiDecisionType("MANUAL");
        command.setAiConfidence(1.0);
        command.setPriority(1);
        command.setIsTest(false);
        command.setRetryCount(0);
        command.setMaxRetryCount(5);
        command.setTimeoutSeconds(10);
        command.setRemarks("紧急停止: " + reason);
        
        irrigationCommandMapper.insert(command);
        
        // 立即发送紧急停止命令
        try {
            mqttCommandService.sendEmergencyStopCommand(command);
            updateCommandStatus(command.getId(), "SENT", "紧急停止命令已发送");
        } catch (Exception e) {
            log.error("发送紧急停止命令失败: {}", e.getMessage(), e);
            updateCommandStatus(command.getId(), "FAILED", "紧急停止命令发送失败: " + e.getMessage());
        }
        
        return command;
    }

    @Override
    @Transactional
    public void executeCommand(Long commandId) {
        IrrigationCommand command = irrigationCommandMapper.selectById(commandId);
        if (command == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "命令不存在");
        }
        
        if (!"PENDING".equals(command.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_OPERATION, "命令状态不允许执行");
        }
        
        try {
            mqttCommandService.sendIrrigationCommand(command);
            updateCommandStatus(commandId, "SENT", "命令已重新发送");
        } catch (Exception e) {
            log.error("执行命令失败: {}", e.getMessage(), e);
            updateCommandStatus(commandId, "FAILED", "命令执行失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public void updateCommandStatus(Long commandId, String status, String resultMessage) {
        IrrigationCommand command = irrigationCommandMapper.selectById(commandId);
        if (command == null) {
            log.warn("更新命令状态失败，命令不存在: {}", commandId);
            return;
        }
        
        OffsetDateTime now = OffsetDateTime.now();
        command.setStatus(status);
        command.setResultMessage(resultMessage);
        command.setUpdatedAt(now);
        
        // 根据状态设置相应的时间戳
        switch (status) {
            case "SENT":
                command.setSentAt(now);
                break;
            case "ACKNOWLEDGED":
                command.setAcknowledgedAt(now);
                break;
            case "EXECUTING":
                // 执行开始时间未在当前表结构中持久化，保持即可
                break;
            case "COMPLETED":
                command.setCompletedAt(now);
                break;
            case "FAILED":
            case "CANCELLED":
                command.setCompletedAt(now);
                break;
        }
        
        irrigationCommandMapper.updateById(command);
        log.info("命令状态已更新 - ID: {}, 状态: {}, 消息: {}", commandId, status, resultMessage);
    }

    // 规范化命令类型到 schema.sql 中允许值集合
    private String normalizeCommandType(String input) {
        if (input == null || input.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "命令类型不能为空");
        }
        String t = input.trim().toUpperCase();
        // 统一将各类“灌溉开始”类型映射为 START_IRRIGATION
        if (t.equals("MANUAL_IRRIGATION") || t.equals("AUTO_IRRIGATION")
                || t.equals("EDGE_AI_IRRIGATION") || t.equals("WEATHER_AI_IRRIGATION")
                || t.equals("START") || t.equals("IRRIGATION_START")) {
            return "START_IRRIGATION";
        }
        // 原生允许值直接返回
        if (t.equals("START_IRRIGATION") || t.equals("STOP_IRRIGATION")
                || t.equals("EMERGENCY_STOP") || t.equals("SET_SCHEDULE")
                || t.equals("UPDATE_CONFIG")) {
            return t;
        }
        // 其他常见同义词
        if (t.equals("STOP") || t.equals("IRRIGATION_STOP")) {
            return "STOP_IRRIGATION";
        }
        throw new BusinessException(ErrorCode.PARAM_INVALID,
                "不支持的命令类型: " + input + ", 允许值: START_IRRIGATION, STOP_IRRIGATION, EMERGENCY_STOP, SET_SCHEDULE, UPDATE_CONFIG");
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

    // 序列化载荷为JSON字符串
    private String serializePayload(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload == null ? new HashMap<>() : payload);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "命令载荷序列化失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public void handleDeviceAck(String deviceUid, String mqttMessageId, Map<String, Object> ackData) {
        LambdaQueryWrapper<IrrigationCommand> sentWrapper = new LambdaQueryWrapper<>();
        sentWrapper.eq(IrrigationCommand::getDeviceUid, deviceUid)
                .eq(IrrigationCommand::getStatus, "SENT");
        List<IrrigationCommand> commands = irrigationCommandMapper.selectList(sentWrapper);
        
        for (IrrigationCommand command : commands) {
            if (mqttMessageId.equals(command.getMqttMessageId())) {
                String ackStatus = (String) ackData.get("status");
                String message = (String) ackData.get("message");
                
                if ("SUCCESS".equals(ackStatus)) {
                    updateCommandStatus(command.getId(), "COMPLETED", "设备确认执行成功: " + message);
                } else {
                    updateCommandStatus(command.getId(), "FAILED", "设备执行失败: " + message);
                }
                break;
            }
        }
    }

    @Override
    @Transactional
    public void handleDeviceStatusUpdate(String deviceUid, Map<String, Object> statusData) {
        // 处理设备状态更新，可能影响正在执行的命令
        String deviceStatus = (String) statusData.get("status");
        
        if ("OFFLINE".equals(deviceStatus)) {
            // 设备离线，将所有SENT状态的命令标记为失败
            LambdaQueryWrapper<IrrigationCommand> sentWrapper = new LambdaQueryWrapper<>();
            sentWrapper.eq(IrrigationCommand::getDeviceUid, deviceUid)
                    .eq(IrrigationCommand::getStatus, "SENT");
            List<IrrigationCommand> sentCommands = irrigationCommandMapper.selectList(sentWrapper);
            for (IrrigationCommand command : sentCommands) {
                updateCommandStatus(command.getId(), "FAILED", "设备离线");
            }
        }
        
        log.info("处理设备状态更新 - 设备: {}, 状态: {}", deviceUid, deviceStatus);
    }

    @Override
    @Transactional
    public void cancelCommand(Long commandId, String reason) {
        IrrigationCommand command = irrigationCommandMapper.selectById(commandId);
        if (command == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "命令不存在");
        }
        
        if ("COMPLETED".equals(command.getStatus()) || "CANCELLED".equals(command.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_OPERATION, "命令已完成或已取消，无法取消");
        }
        
        updateCommandStatus(commandId, "CANCELLED", "用户取消: " + reason);
        
        // 如果命令已发送，尝试发送取消命令到设备
        if ("SENT".equals(command.getStatus())) {
            try {
                mqttCommandService.sendEmergencyStopCommand(command);
            } catch (Exception e) {
                log.error("发送取消命令失败: {}", e.getMessage(), e);
            }
        }
    }

    @Override
    @Transactional
    public void retryCommand(Long commandId) {
        IrrigationCommand command = irrigationCommandMapper.selectById(commandId);
        if (command == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "命令不存在");
        }
        
        if (!"FAILED".equals(command.getStatus())) {
            throw new BusinessException(ErrorCode.INVALID_OPERATION, "只能重试失败的命令");
        }
        
        if (command.getRetryCount() >= command.getMaxRetryCount()) {
            throw new BusinessException(ErrorCode.INVALID_OPERATION, "已达到最大重试次数");
        }
        
        command.setRetryCount(command.getRetryCount() + 1);
        command.setStatus("PENDING");
        command.setUpdatedAt(OffsetDateTime.now());
        irrigationCommandMapper.updateById(command);
        
        executeCommand(commandId);
    }

    @Override
    public void handleTimeoutCommands() {
        OffsetDateTime timeoutThreshold = OffsetDateTime.now().minusMinutes(5);
        LambdaQueryWrapper<IrrigationCommand> timeoutWrapper = new LambdaQueryWrapper<>();
        timeoutWrapper
                .and(w -> w.eq(IrrigationCommand::getStatus, "SENT")
                        .lt(IrrigationCommand::getSentAt, timeoutThreshold))
                .or(w -> w.eq(IrrigationCommand::getStatus, "EXECUTING")
                        .lt(IrrigationCommand::getAcknowledgedAt, timeoutThreshold));
        List<IrrigationCommand> timeoutCommands = irrigationCommandMapper.selectList(timeoutWrapper);
        
        for (IrrigationCommand command : timeoutCommands) {
            if (command.getRetryCount() < command.getMaxRetryCount()) {
                log.info("重试超时命令 - ID: {}", command.getId());
                retryCommand(command.getId());
            } else {
                log.warn("命令超时且达到最大重试次数 - ID: {}", command.getId());
                updateCommandStatus(command.getId(), "FAILED", "命令超时");
            }
        }
    }

    @Override
    public List<IrrigationCommand> getCommandHistory(String deviceUid, int limit) {
        LambdaQueryWrapper<IrrigationCommand> historyWrapper = new LambdaQueryWrapper<>();
        historyWrapper.eq(IrrigationCommand::getDeviceUid, deviceUid)
                .orderByDesc(IrrigationCommand::getRequestedAt);
        List<IrrigationCommand> list = irrigationCommandMapper.selectList(historyWrapper);
        return list.size() > limit ? list.subList(0, Math.max(limit, 0)) : list;
    }

    @Override
    public Map<String, Object> getCommandStatistics(String deviceUid, OffsetDateTime startTime, OffsetDateTime endTime) {
        Map<String, Object> stats = new HashMap<>();
        
        LambdaQueryWrapper<IrrigationCommand> rangeWrapper = new LambdaQueryWrapper<>();
        rangeWrapper.eq(IrrigationCommand::getDeviceUid, deviceUid)
                .ge(IrrigationCommand::getRequestedAt, startTime)
                .le(IrrigationCommand::getRequestedAt, endTime);
        List<IrrigationCommand> commands = irrigationCommandMapper.selectList(rangeWrapper);
        
        long totalCommands = commands.size();
        long successfulCommands = commands.stream().filter(cmd -> "COMPLETED".equals(cmd.getStatus())).count();
        long failedCommands = commands.stream().filter(cmd -> "FAILED".equals(cmd.getStatus())).count();
        long pendingCommands = commands.stream().filter(cmd -> "PENDING".equals(cmd.getStatus()) || "SENT".equals(cmd.getStatus())).count();
        
        stats.put("totalCommands", totalCommands);
        stats.put("successfulCommands", successfulCommands);
        stats.put("failedCommands", failedCommands);
        stats.put("pendingCommands", pendingCommands);
        stats.put("successRate", totalCommands > 0 ? (double) successfulCommands / totalCommands : 0.0);
        
        // AI决策统计
        Map<String, Long> aiDecisionStats = new HashMap<>();
        commands.forEach(cmd -> {
            String aiType = cmd.getAiDecisionType();
            aiDecisionStats.put(aiType, aiDecisionStats.getOrDefault(aiType, 0L) + 1);
        });
        stats.put("aiDecisionStats", aiDecisionStats);
        
        return stats;
    }
}