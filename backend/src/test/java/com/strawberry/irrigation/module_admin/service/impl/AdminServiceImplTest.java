package com.strawberry.irrigation.module_admin.service.impl;

import com.strawberry.irrigation.common.exception.BusinessException;
import com.strawberry.irrigation.module_admin.dto.AdminStatsResponse;
import com.strawberry.irrigation.module_auth.service.AuthService;
import com.strawberry.irrigation.module_device.dao.DeviceMapper;
import com.strawberry.irrigation.module_device.dto.DeviceResponse;
import com.strawberry.irrigation.module_device.entity.Device;
import com.strawberry.irrigation.module_user.dao.UserMapper;
import com.strawberry.irrigation.module_user.dto.UserResponse;
import com.strawberry.irrigation.module_user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 管理员服务实现类测试
 * 覆盖管理员模块的核心服务逻辑：统计、用户状态更新、令牌撤销、在线设备查询与分页校验
 */
@SpringBootTest(classes = AdminServiceImpl.class)
@TestPropertySource(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration," +
                "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration," +
                "org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration"
})
@Import({AdminServiceImpl.class})
@DisplayName("管理员服务实现类测试")
class AdminServiceImplTest {

    @Autowired
    private AdminServiceImpl adminService;

    @MockBean
    private UserMapper userMapper;

    @MockBean
    private DeviceMapper deviceMapper;

    @MockBean
    private AuthService authService;

    private User mockUser;
    private Device mockOnlineDevice;

    @BeforeEach
    void setUp() {
        mockUser = new User();
        mockUser.setId(1L);
        mockUser.setUsername("admin001");
        mockUser.setPasswordHash("hash");
        mockUser.setRealName("管理员");
        mockUser.setPhoneNumber("13800000000");
        mockUser.setUserType("ADMIN");
        mockUser.setEmail("admin001@irrigation.com");
        mockUser.setStatus("ACTIVE");
        mockUser.setCreatedAt(OffsetDateTime.now());
        mockUser.setUpdatedAt(OffsetDateTime.now());

        mockOnlineDevice = new Device();
        mockOnlineDevice.setId(100L);
        mockOnlineDevice.setDeviceUid("DEV100");
        mockOnlineDevice.setName("在线设备");
        mockOnlineDevice.setType("GATEWAY");
        mockOnlineDevice.setStatus("ONLINE");
    }

    @Nested
    @DisplayName("统计总览测试")
    class StatsTests {
        @Test
        @DisplayName("汇总统计 - 成功")
        void getStats_成功() {
            // 顺序桩：按调用顺序返回 users 总数、ADMIN、FARMER、ACTIVE、INACTIVE、BANNED
            when(userMapper.selectCount(any())).thenReturn(
                    10L, // total
                    2L,  // ADMIN
                    8L,  // FARMER
                    5L,  // ACTIVE
                    3L,  // INACTIVE
                    2L   // BANNED
            );
            when(deviceMapper.selectCount(any())).thenReturn(3L); // ONLINE devices

            AdminStatsResponse stats = adminService.getStats();

            assertNotNull(stats);
            assertEquals(10L, stats.getUserTotal());
            assertEquals(2L, stats.getAdminCount());
            assertEquals(8L, stats.getFarmerCount());
            assertEquals(5L, stats.getActiveCount());
            assertEquals(3L, stats.getInactiveCount());
            assertEquals(2L, stats.getBannedCount());
            assertEquals(3L, stats.getDeviceOnlineCount());

            verify(userMapper, times(6)).selectCount(any());
            verify(deviceMapper, times(1)).selectCount(any());
        }
    }

    @Nested
    @DisplayName("用户状态更新测试")
    class UpdateUserStatusTests {
        @Test
        @DisplayName("更新为ACTIVE - 成功")
        void updateUserStatus_ACTIVE_成功() {
            when(userMapper.selectById(1L)).thenReturn(mockUser);
            when(userMapper.update(isNull(), any())).thenReturn(1);

            User updatedUser = new User();
            updatedUser.setId(mockUser.getId());
            updatedUser.setUsername(mockUser.getUsername());
            updatedUser.setRealName(mockUser.getRealName());
            updatedUser.setPhoneNumber(mockUser.getPhoneNumber());
            updatedUser.setUserType(mockUser.getUserType());
            updatedUser.setEmail(mockUser.getEmail());
            updatedUser.setStatus("ACTIVE");
            updatedUser.setCreatedAt(mockUser.getCreatedAt());
            updatedUser.setUpdatedAt(mockUser.getUpdatedAt());
            when(userMapper.selectById(1L)).thenReturn(mockUser, updatedUser);

            UserResponse resp = adminService.updateUserStatus(1L, "ACTIVE", "恢复启用");

            assertNotNull(resp);
            assertEquals("ACTIVE", resp.getStatus());
            verify(userMapper, times(2)).selectById(1L);
            verify(userMapper, times(1)).update(isNull(), any());
            verify(authService, never()).revokeAllTokens(anyLong());
        }

        @Test
        @DisplayName("更新为BANNED - 自动撤销令牌")
        void updateUserStatus_BANNED_撤销令牌() {
            when(userMapper.selectById(1L)).thenReturn(mockUser);
            when(userMapper.update(isNull(), any())).thenReturn(1);
            User bannedUser = new User();
            bannedUser.setId(mockUser.getId());
            bannedUser.setUsername(mockUser.getUsername());
            bannedUser.setStatus("BANNED");
            when(userMapper.selectById(1L)).thenReturn(mockUser, bannedUser);

            UserResponse resp = adminService.updateUserStatus(1L, "BANNED", "违规禁用");

            assertNotNull(resp);
            assertEquals("BANNED", resp.getStatus());
            verify(authService, times(1)).revokeAllTokens(1L);
        }

        @Test
        @DisplayName("非法状态 - 抛出异常")
        void updateUserStatus_非法状态_抛出异常() {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> adminService.updateUserStatus(1L, "INVALID", null));
            assertTrue(ex.getMessage().contains("非法的用户状态"));
            verify(userMapper, never()).selectById(anyLong());
            verify(userMapper, never()).update(any(), any());
        }
    }

    @Nested
    @DisplayName("令牌撤销测试")
    class RevokeTokensTests {
        @Test
        @DisplayName("用户存在 - 撤销所有令牌")
        void revokeAllTokens_用户存在_成功() {
            when(userMapper.selectById(1L)).thenReturn(mockUser);

            assertDoesNotThrow(() -> adminService.revokeAllTokens(1L));
            verify(authService, times(1)).revokeAllTokens(1L);
        }

        @Test
        @DisplayName("用户不存在 - 抛出异常")
        void revokeAllTokens_用户不存在_抛出异常() {
            when(userMapper.selectById(999L)).thenReturn(null);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> adminService.revokeAllTokens(999L));
            assertTrue(ex.getMessage().contains("用户不存在"));
            verify(authService, never()).revokeAllTokens(anyLong());
        }
    }

    @Nested
    @DisplayName("在线设备查询测试")
    class OnlineDevicesTests {
        @Test
        @DisplayName("有效分页参数 - 返回在线设备列表")
        void getOnlineDevices_有效分页_返回列表() {
            when(deviceMapper.selectList(any())).thenReturn(Arrays.asList(mockOnlineDevice));

            List<DeviceResponse> list = adminService.getOnlineDevices(1, 10);

            assertNotNull(list);
            assertEquals(1, list.size());
            assertEquals("DEV100", list.get(0).getDeviceUid());
            verify(deviceMapper, times(1)).selectList(any());
        }

        @Test
        @DisplayName("无效页码 - 抛出异常")
        void getOnlineDevices_无效页码_抛出异常() {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> adminService.getOnlineDevices(0, 10));
            assertTrue(ex.getMessage().contains("页码必须大于0"));
            verify(deviceMapper, never()).selectList(any());
        }

        @Test
        @DisplayName("无效大小 - 抛出异常")
        void getOnlineDevices_无效大小_抛出异常() {
            BusinessException ex1 = assertThrows(BusinessException.class,
                    () -> adminService.getOnlineDevices(1, 0));
            BusinessException ex2 = assertThrows(BusinessException.class,
                    () -> adminService.getOnlineDevices(1, 101));

            assertTrue(ex1.getMessage().contains("每页大小必须在1-100之间"));
            assertTrue(ex2.getMessage().contains("每页大小必须在1-100之间"));
            verify(deviceMapper, never()).selectList(any());
        }
    }
}