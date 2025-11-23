package com.strawberry.irrigation.module_control.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 紧急停止请求DTO
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class EmergencyStopRequest {
    
    @NotBlank(message = "设备UID不能为空")
    private String deviceUid;
    
    private String reason;
    
    @NotNull(message = "用户ID不能为空")
    private Long userId;
}