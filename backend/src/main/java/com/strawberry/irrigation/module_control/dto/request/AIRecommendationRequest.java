package com.strawberry.irrigation.module_control.dto.request;

import com.strawberry.irrigation.module_control.dto.common.SensorData;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * AI推荐请求DTO
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class AIRecommendationRequest {
    
    @NotBlank(message = "设备UID不能为空")
    private String deviceUid;
    
    /**
     * AI决策策略类型
     * EDGE_AI: Edge AI决策
     * WEATHER_AI: 天气AI决策
     * HYBRID_AI: 混合AI决策
     * RULE_BASED: 规则决策
     */
    private String strategy = "RULE_BASED";
    
    /**
     * 传感器数据
     * 包含土壤湿度、温度、光照强度等
     */
    @Valid
    private SensorData sensorData;
}