package com.strawberry.irrigation.module_admin.controller;

import com.strawberry.irrigation.common.response.Result;
import com.strawberry.irrigation.module_admin.dto.AdminStatsResponse;
import com.strawberry.irrigation.module_admin.dto.AdminUpdateUserStatusRequest;
import com.strawberry.irrigation.module_admin.service.AdminService;
import com.strawberry.irrigation.module_user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;

/**
 * 管理员模块控制器
 * 
 * 通俗解释：这是管理员的“控制面板入口”，提供管理员专属的管理接口。
 * 专业解释：对外暴露 /api/admin 下的 REST API，封装用户状态管理、令牌撤销、统计查询等能力。
 * 项目中怎么用：前端或其他系统以管理员身份调用这些接口完成运维与治理操作。
 */
@Validated
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    /**
     * 获取系统关键统计数据（用户与设备）
     * 
     * 返回：用户总数/分类型与分状态统计、在线设备数量等
     */
    @GetMapping("/stats")
    public Result<AdminStatsResponse> getStats() {
        return Result.success(adminService.getStats());
    }

    /**
     * 管理员更新指定用户的状态（ACTIVE/INACTIVE/BANNED）
     * 
     * 路径参数：用户ID
     * 请求体：目标状态（带校验）
     * 返回：更新后的用户信息
     */
    @PutMapping("/users/{id}/status")
    public Result<UserResponse> updateUserStatus(
            @PathVariable("id") @Min(1) Long userId,
            @Valid @RequestBody AdminUpdateUserStatusRequest request
    ) {
        return Result.success(adminService.updateUserStatus(userId, request.getStatus(), request.getRemark()));
    }

    /**
     * 撤销指定用户的所有刷新令牌（强制下线）
     * 
     * 路径参数：用户ID
     * 返回：操作结果（无数据负载）
     */
    @PostMapping("/tokens/revoke/{userId}")
    public Result<Void> revokeAllTokens(@PathVariable("userId") @Min(1) Long userId) {
        adminService.revokeAllTokens(userId);
        return Result.success();
    }

    /**
     * 查询在线设备列表（可选分页）
     * 
     * 说明：便于管理员快速了解当前在线设备运行情况。
     */
    @GetMapping("/devices/online")
    public Result<List<com.strawberry.irrigation.module_device.dto.DeviceResponse>> getOnlineDevices(
            @RequestParam(value = "page", required = false, defaultValue = "1") int page,
            @RequestParam(value = "size", required = false, defaultValue = "20") int size
    ) {
        return Result.success(adminService.getOnlineDevices(page, size));
    }
}