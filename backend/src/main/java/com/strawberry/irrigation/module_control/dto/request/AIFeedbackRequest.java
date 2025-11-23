package com.strawberry.irrigation.module_control.dto.request;

import lombok.Data;

/**
 * AI反馈请求DTO
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class AIFeedbackRequest {
    
    private String feedback;
    
    private String executionResult;
}