package com.strawberry.irrigation.module_control.service;

import com.strawberry.irrigation.module_control.entity.IrrigationCommand;

import java.util.List;
import java.util.Map;
import java.time.OffsetDateTime;

/**
 * 灌溉命令服务接口
 * 说明：提供灌溉命令的业务逻辑处理，包括命令创建、执行、状态管理等
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
public interface IrrigationCommandService {

    /**
     * 创建手动灌溉命令
     * 
     * @param deviceUid 设备UID
     * @param duration 灌溉时长（秒）
     * @param intensity 灌溉强度（0.0-1.0）
     * @param requestedBy 请求用户ID
     * @param reason 灌溉原因
     * @return 创建的命令
     */
    IrrigationCommand createManualCommand(String deviceUid, String commandType,
                                         Map<String, Object> payload, Long userId);

    /**
     * 创建AI决策灌溉命令（简化版本）
     * 
     * @param deviceUid 设备UID
     * @param aiDecisionType AI决策类型
     * @param userId 用户ID
     * @return 创建的命令
     */
    IrrigationCommand createAICommand(String deviceUid, String aiDecisionType, Long userId);

    /**
     * 创建AI决策灌溉命令（带传感器数据）
     * 
     * @param deviceUid 设备UID
     * @param aiDecisionType AI决策类型
     * @param userId 用户ID
     * @param sensorData 传感器数据
     * @return 创建的命令
     */
    IrrigationCommand createAICommand(String deviceUid, String aiDecisionType, Long userId, Map<String, Object> sensorData);

    /**
     * 创建紧急停止命令
     * 
     * @param deviceUid 设备UID
     * @param requestedBy 请求用户ID
     * @param reason 停止原因
     * @return 创建的命令
     */
    IrrigationCommand createEmergencyStopCommand(String deviceUid, String reason, Long userId);

    /**
     * 执行命令（发送到设备）
     * 
     * @param commandId 命令ID
     * @return 是否执行成功
     */
    void executeCommand(Long commandId);

    /**
     * 批量执行待处理命令
     * 
     * @return 执行的命令数量
     */
    // 批量执行待处理命令（如需）
    // int executePendingCommands();

    /**
     * 更新命令状态
     * 
     * @param commandId 命令ID
     * @param status 新状态
     * @param resultMessage 结果消息
     * @return 是否更新成功
     */
    void updateCommandStatus(Long commandId, String status, String resultMessage);

    /**
     * 处理设备确认消息
     * 
     * @param deviceUid 设备UID
     * @param mqttMessageId MQTT消息ID
     * @return 是否处理成功
     */
    void handleDeviceAck(String deviceUid, String mqttMessageId, Map<String, Object> ackData);

    /**
     * 处理设备执行状态更新
     * 
     * @param deviceUid 设备UID
     * @param mqttMessageId MQTT消息ID
     * @param status 执行状态
     * @param resultMessage 结果消息
     * @return 是否处理成功
     */
    void handleDeviceStatusUpdate(String deviceUid, Map<String, Object> statusData);

    /**
     * 取消命令
     * 
     * @param commandId 命令ID
     * @param reason 取消原因
     * @return 是否取消成功
     */
    void cancelCommand(Long commandId, String reason);

    /**
     * 重试失败的命令
     * 
     * @param commandId 命令ID
     * @return 是否重试成功
     */
    void retryCommand(Long commandId);

    /**
     * 处理超时命令
     * 
     * @return 处理的超时命令数量
     */
    void handleTimeoutCommands();

    /**
     * 根据设备UID查询命令历史
     * 
     * @param deviceUid 设备UID
     * @param limit 限制数量
     * @return 命令历史列表
     */
    List<IrrigationCommand> getCommandHistory(String deviceUid, int limit);

    /**
     * 根据命令ID查询命令详情
     * 
     * @param commandId 命令ID
     * @return 命令详情
     */
    // 可选：获取命令详情
    // IrrigationCommand getCommandById(Long commandId);

    /**
     * 查询待处理的命令
     * 
     * @return 待处理命令列表
     */
    // List<IrrigationCommand> getPendingCommands();

    /**
     * 查询正在执行的命令
     * 
     * @return 正在执行的命令列表
     */
    // List<IrrigationCommand> getExecutingCommands();

    /**
     * 检查设备是否有正在执行的灌溉命令
     * 
     * @param deviceUid 设备UID
     * @return 是否有正在执行的命令
     */
    // boolean hasExecutingCommand(String deviceUid);

    /**
     * 获取设备最近的成功灌溉命令
     * 
     * @param deviceUid 设备UID
     * @return 最近成功的命令
     */
    // IrrigationCommand getLastSuccessfulCommand(String deviceUid);

    /**
     * 统计命令执行情况
     * 
     * @param deviceUid 设备UID（可选）
     * @param hours 统计时间范围（小时）
     * @return 统计结果
     */
    // CommandExecutionStats getExecutionStats(String deviceUid, int hours);

    /**
     * 获取命令统计（区间）
     */
    Map<String, Object> getCommandStatistics(String deviceUid, OffsetDateTime startTime, OffsetDateTime endTime);

    /**
     * 命令执行统计结果类
     */
    class CommandExecutionStats {
        private Long totalCommands;
        private Long successfulCommands;
        private Long failedCommands;
        private Long timeoutCommands;
        private Long cancelledCommands;
        private Double successRate;
        private Double avgExecutionTime;

        // Constructors
        public CommandExecutionStats() {}

        public CommandExecutionStats(Long totalCommands, Long successfulCommands, Long failedCommands,
                                   Long timeoutCommands, Long cancelledCommands) {
            this.totalCommands = totalCommands;
            this.successfulCommands = successfulCommands;
            this.failedCommands = failedCommands;
            this.timeoutCommands = timeoutCommands;
            this.cancelledCommands = cancelledCommands;
            this.successRate = totalCommands > 0 ? successfulCommands.doubleValue() / totalCommands.doubleValue() : 0.0;
        }

        // Getters and Setters
        public Long getTotalCommands() { return totalCommands; }
        public void setTotalCommands(Long totalCommands) { this.totalCommands = totalCommands; }

        public Long getSuccessfulCommands() { return successfulCommands; }
        public void setSuccessfulCommands(Long successfulCommands) { this.successfulCommands = successfulCommands; }

        public Long getFailedCommands() { return failedCommands; }
        public void setFailedCommands(Long failedCommands) { this.failedCommands = failedCommands; }

        public Long getTimeoutCommands() { return timeoutCommands; }
        public void setTimeoutCommands(Long timeoutCommands) { this.timeoutCommands = timeoutCommands; }

        public Long getCancelledCommands() { return cancelledCommands; }
        public void setCancelledCommands(Long cancelledCommands) { this.cancelledCommands = cancelledCommands; }

        public Double getSuccessRate() { return successRate; }
        public void setSuccessRate(Double successRate) { this.successRate = successRate; }

        public Double getAvgExecutionTime() { return avgExecutionTime; }
        public void setAvgExecutionTime(Double avgExecutionTime) { this.avgExecutionTime = avgExecutionTime; }
    }
}