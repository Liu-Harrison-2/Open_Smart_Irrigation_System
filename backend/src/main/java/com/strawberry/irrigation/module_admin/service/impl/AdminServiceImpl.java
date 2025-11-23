package com.strawberry.irrigation.module_admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.strawberry.irrigation.common.constants.SystemConstants;
import com.strawberry.irrigation.common.exception.BusinessException;
import com.strawberry.irrigation.module_admin.dto.AdminStatsResponse;
import com.strawberry.irrigation.module_admin.service.AdminService;
import com.strawberry.irrigation.module_auth.service.AuthService;
import com.strawberry.irrigation.module_device.dao.DeviceMapper;
import com.strawberry.irrigation.module_device.dto.DeviceResponse;
import com.strawberry.irrigation.module_device.entity.Device;
import com.strawberry.irrigation.module_user.dao.UserMapper;
import com.strawberry.irrigation.module_user.dto.UserResponse;
import com.strawberry.irrigation.module_user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理员领域服务实现
 * 
 * 通俗解释：这是管理员“工具箱”的具体实现，真正执行管理任务的人。
 * 专业解释：实现管理员模块的核心业务逻辑，复用用户、设备与认证模块的既有能力。
 * 设计原则：
 * - 复用现有 Mapper 与 DTO，保持代码风格与架构一致
 * - 通过 QueryWrapper 与 UpdateWrapper 编写查询/更新，统一ORM风格
 * - 关键入口使用事务，确保管理操作的原子性
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminServiceImpl implements AdminService {

    private final UserMapper userMapper;
    private final DeviceMapper deviceMapper;
    private final AuthService authService;

    /**
     * 获取管理统计数据
     */
    @Override
    public AdminStatsResponse getStats() {
        // 统计用户总数：不加条件，直接对 users 表计数
        long userTotal = userMapper.selectCount(null);

        // 统计管理员数量：过滤条件 users.user_type = 'ADMIN'
        QueryWrapper<User> adminQ = new QueryWrapper<>();
        adminQ.eq("user_type", SystemConstants.USER_TYPE_ADMIN);
        long adminCount = userMapper.selectCount(adminQ);

        // 统计农户数量：过滤条件 users.user_type = 'FARMER'
        QueryWrapper<User> farmerQ = new QueryWrapper<>();
        farmerQ.eq("user_type", SystemConstants.USER_TYPE_FARMER);
        long farmerCount = userMapper.selectCount(farmerQ);

        // 统计不同状态的用户数量：分别按 ACTIVE / INACTIVE / BANNED 过滤计数
        // ACTIVE：已激活用户
        QueryWrapper<User> activeQ = new QueryWrapper<>();
        activeQ.eq("status", SystemConstants.USER_STATUS_ACTIVE);
        long activeCount = userMapper.selectCount(activeQ);

        // INACTIVE：未激活用户（例如注册后未通过审核）
        QueryWrapper<User> inactiveQ = new QueryWrapper<>();
        inactiveQ.eq("status", SystemConstants.USER_STATUS_INACTIVE);
        long inactiveCount = userMapper.selectCount(inactiveQ);

        // BANNED：被禁用用户（无法登录与使用系统）
        QueryWrapper<User> bannedQ = new QueryWrapper<>();
        bannedQ.eq("status", SystemConstants.USER_STATUS_BANNED);
        long bannedCount = userMapper.selectCount(bannedQ);

        // 统计在线设备数量：过滤条件 devices.status = 'ONLINE'
        QueryWrapper<Device> onlineQ = new QueryWrapper<>();
        onlineQ.eq("status", "ONLINE");
        long deviceOnlineCount = deviceMapper.selectCount(onlineQ);

        return new AdminStatsResponse(
                userTotal,
                adminCount,
                farmerCount,
                activeCount,
                inactiveCount,
                bannedCount,
                deviceOnlineCount
        );
    }

    /**
     * 更新用户状态
     */
    @Override
    @Transactional
    public UserResponse updateUserStatus(Long userId, String status, String remark) {
        // 1. 校验目标状态
        if (!SystemConstants.USER_STATUS_ACTIVE.equals(status) &&
            !SystemConstants.USER_STATUS_INACTIVE.equals(status) &&
            !SystemConstants.USER_STATUS_BANNED.equals(status)) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "非法的用户状态");
        }

        // 2. 检查用户是否存在
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, SystemConstants.USER_NOT_FOUND);
        }

        // 3. 构建更新条件
        UpdateWrapper<User> uw = new UpdateWrapper<>();
        uw.eq("id", userId)
          .set("status", status);
        if (remark != null) {
            uw.set("remark", remark);
        }

        // 4. 执行更新
        userMapper.update(null, uw);

        // 5. 管理策略：当禁用用户时，强制撤销其所有令牌
        if (SystemConstants.USER_STATUS_BANNED.equals(status)) {
            authService.revokeAllTokens(userId);
            log.info("管理员禁用用户并撤销令牌，userId={}", userId);
        }

        // 6. 返回最新信息
        User updated = userMapper.selectById(userId);
        return new UserResponse(updated);
    }

    /**
     * 撤销指定用户的所有刷新令牌
     */
    @Override
    @Transactional
    public void revokeAllTokens(Long userId) {
        // 检查用户是否存在
        if (userMapper.selectById(userId) == null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, SystemConstants.USER_NOT_FOUND);
        }
        authService.revokeAllTokens(userId);
        log.info("管理员撤销用户所有令牌，userId={}", userId);
    }

    /**
     * 查询在线设备列表（分页）
     */
    @Override
    public List<DeviceResponse> getOnlineDevices(int page, int size) {
        if (page < 1) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "页码必须大于0");
        }
        if (size < 1 || size > 100) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "每页大小必须在1-100之间");
        }

        QueryWrapper<Device> qw = new QueryWrapper<>();
        qw.eq("status", "ONLINE")
          .orderByDesc("last_heartbeat")
          .last("limit " + size + " offset " + ((page - 1) * size));

        List<Device> devices = deviceMapper.selectList(qw);
        return devices.stream().map(DeviceResponse::new).collect(Collectors.toList());
    }
}