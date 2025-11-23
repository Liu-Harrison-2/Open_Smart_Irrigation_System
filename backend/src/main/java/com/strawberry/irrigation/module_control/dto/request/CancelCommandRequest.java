package com.strawberry.irrigation.module_control.dto.request;

import lombok.Data;

/**
 * 取消命令请求DTO
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class CancelCommandRequest {
    
    private String reason;
}