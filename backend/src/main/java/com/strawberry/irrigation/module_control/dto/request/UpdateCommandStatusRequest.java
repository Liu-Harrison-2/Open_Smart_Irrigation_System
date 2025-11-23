package com.strawberry.irrigation.module_control.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新命令状态请求DTO
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class UpdateCommandStatusRequest {
    
    @NotBlank(message = "状态不能为空")
    private String status;
    
    private String resultMessage;
}