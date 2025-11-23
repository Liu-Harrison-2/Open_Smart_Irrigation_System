package com.strawberry.irrigation.module_admin.service;

import com.strawberry.irrigation.module_admin.dto.AdminStatsResponse;
import com.strawberry.irrigation.module_device.dto.DeviceResponse;
import com.strawberry.irrigation.module_user.dto.UserResponse;

import java.util.List;

/**
 * 管理员领域服务接口
 * 
 * 通俗解释：这是“管理员的工具箱”，定义管理员能做的事情。
 * 专业解释：抽象管理员相关的业务能力，如用户状态治理、令牌撤销、系统统计等。
 * 项目中怎么用：控制器调用本接口的实现完成具体管理操作。
 */
public interface AdminService {

    /**
     * 获取管理统计数据
     */
    AdminStatsResponse getStats();

    /**
     * 更新用户状态
     * @param userId 用户ID
     * @param status 目标状态
     * @param remark 备注
     * @return 更新后的用户信息
     */
    UserResponse updateUserStatus(Long userId, String status, String remark);

    /**
     * 撤销指定用户的所有刷新令牌
     * @param userId 用户ID
     */
    void revokeAllTokens(Long userId);

    /**
     * 查询在线设备列表
     */
    List<DeviceResponse> getOnlineDevices(int page, int size);
}