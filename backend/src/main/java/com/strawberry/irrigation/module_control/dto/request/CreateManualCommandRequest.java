package com.strawberry.irrigation.module_control.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 创建手动灌溉命令请求DTO
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class CreateManualCommandRequest {
    
    @NotBlank(message = "设备UID不能为空")
    private String deviceUid;
    
    @NotBlank(message = "命令类型不能为空")
    private String commandType;
    
    private Map<String, Object> payload;
    
    @NotNull(message = "用户ID不能为空")
    private Long userId;
}