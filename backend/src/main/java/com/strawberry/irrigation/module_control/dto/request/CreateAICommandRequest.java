package com.strawberry.irrigation.module_control.dto.request;

import com.strawberry.irrigation.module_control.dto.common.SensorData;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建AI灌溉命令请求DTO
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class CreateAICommandRequest {
    
    @NotBlank(message = "设备UID不能为空")
    private String deviceUid;
    
    @NotBlank(message = "AI决策类型不能为空")
    private String aiDecisionType;
    
    @NotNull(message = "用户ID不能为空")
    private Long userId;
    
    /**
     * 传感器数据
     * AI决策需要的传感器输入数据
     */
    @Valid
    private SensorData sensorData;
}