package com.strawberry.irrigation.module_control.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

/**
 * 创建策略请求DTO
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class CreateStrategyRequest {
    
    @NotBlank(message = "策略名称不能为空")
    private String strategyName;
    
    @NotBlank(message = "策略类型不能为空")
    private String strategyType;
    
    private Map<String, Object> configuration;
}