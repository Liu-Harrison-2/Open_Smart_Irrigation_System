package com.strawberry.irrigation.module_admin.dto;

import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 管理员更新用户状态请求 DTO
 * 
 * 通俗解释：装着“要把用户改成什么状态”的小盒子。
 * 专业解释：承载管理员更新用户状态的输入参数，包含目标状态与备注。
 * 项目中怎么用：AdminController 接收并校验后，交由 AdminService 执行业务。
 */
@Data
public class AdminUpdateUserStatusRequest {
    
    /**
     * 目标用户状态
     * 允许值：ACTIVE / INACTIVE / BANNED
     */
    @Pattern(regexp = "^(ACTIVE|INACTIVE|BANNED)$", message = "用户状态只能是ACTIVE、INACTIVE或BANNED")
    private String status;

    /**
     * 备注信息（可选）
     */
    private String remark;
}