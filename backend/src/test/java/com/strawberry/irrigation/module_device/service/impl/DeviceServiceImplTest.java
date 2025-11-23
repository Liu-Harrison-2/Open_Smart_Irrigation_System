package com.strawberry.irrigation.module_device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.strawberry.irrigation.common.exception.BusinessException;
import com.strawberry.irrigation.module_device.dao.DeviceCommandMapper;
import com.strawberry.irrigation.module_device.dao.DeviceHeartbeatMapper;
import com.strawberry.irrigation.module_device.dao.DeviceMapper;
import com.strawberry.irrigation.module_device.dto.*;
import com.strawberry.irrigation.module_device.entity.Device;
import com.strawberry.irrigation.module_device.entity.DeviceCommand;
import com.strawberry.irrigation.module_device.entity.DeviceHeartbeat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 设备服务实现类测试
 * 测试设备业务逻辑的核心功能
 * 
 * 测试覆盖范围：
 * 1. 设备创建业务逻辑
 * 2. 设备查询业务逻辑
 * 3. 设备更新业务逻辑
 * 4. 设备删除业务逻辑
 * 5. 设备心跳处理逻辑
 * 6. 设备命令查询逻辑
 * 7. 参数校验逻辑
 * 8. 异常处理逻辑
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("设备服务实现类测试")
class DeviceServiceImplTest {

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private DeviceHeartbeatMapper heartbeatMapper;

    @Mock
    private DeviceCommandMapper commandMapper;

    @InjectMocks
    private DeviceServiceImpl deviceService;

    private Device mockDevice;
    private DeviceCreateRequest validCreateRequest;
    private DeviceUpdateRequest validUpdateRequest;
    private HeartbeatRequest validHeartbeatRequest;
    private DeviceCommand mockCommand;
    private DeviceHeartbeat mockHeartbeat;

    @BeforeEach
    void setUp() {
        // 设置模拟设备实体
        mockDevice = new Device();
        mockDevice.setId(1L);
        mockDevice.setDeviceUid("VALVE_001");
        mockDevice.setName("1号阀门");
        mockDevice.setType("VALVE");
        mockDevice.setStatus("ONLINE");
        mockDevice.setZoneName("A区");
        mockDevice.setLocation("温室A-1");
        mockDevice.setInstallPoint("主管道");
        mockDevice.setNetworkType("WIFI");
        mockDevice.setPowerType("AC");
        mockDevice.setCreatedAt(OffsetDateTime.now());
        mockDevice.setUpdatedAt(OffsetDateTime.now());

        // 设置有效的创建请求
        validCreateRequest = new DeviceCreateRequest();
        validCreateRequest.setDeviceUid("VALVE_001");
        validCreateRequest.setName("1号阀门");
        validCreateRequest.setType("VALVE");
        validCreateRequest.setZoneName("A区");
        validCreateRequest.setLocation("温室A-1");
        validCreateRequest.setInstallPoint("主管道");
        validCreateRequest.setNetworkType("WIFI");
        validCreateRequest.setPowerType("AC");
        validCreateRequest.setRemark("测试设备");

        // 设置有效的更新请求
        validUpdateRequest = new DeviceUpdateRequest();
        validUpdateRequest.setName("更新后的设备名称");
        validUpdateRequest.setStatus("ONLINE");
        validUpdateRequest.setZoneName("B区");
        validUpdateRequest.setLocation("温室B-1");
        validUpdateRequest.setRemark("更新后的备注");

        // 设置有效的心跳请求
        validHeartbeatRequest = new HeartbeatRequest();
        validHeartbeatRequest.setDeviceUid("VALVE_001");
        validHeartbeatRequest.setStatus("ONLINE");
        validHeartbeatRequest.setRssi(-45);
        validHeartbeatRequest.setVoltage(12.5);
        validHeartbeatRequest.setPayload("{\"temperature\": 25.6, \"humidity\": 60.2}");

        // 设置模拟命令
        mockCommand = new DeviceCommand();
        mockCommand.setId(1L);
        mockCommand.setDeviceId(1L);
        mockCommand.setCommandType("IRRIGATION_START");
        mockCommand.setStatus("COMPLETED");
        mockCommand.setRequestedAt(OffsetDateTime.now());

        // 设置模拟心跳
        mockHeartbeat = new DeviceHeartbeat();
        mockHeartbeat.setId(1L);
        mockHeartbeat.setDeviceId(1L);
        mockHeartbeat.setStatus("ONLINE");
        mockHeartbeat.setRssi(-45);
        mockHeartbeat.setVoltage(12.5);
        mockHeartbeat.setCreatedAt(OffsetDateTime.now());
    }

    @Nested
    @DisplayName("设备创建测试")
    class CreateDeviceTests {

        @Test
        @DisplayName("正常创建设备 - 成功返回设备信息")
        void createDevice_正常创建_成功返回设备信息() {
            // 模拟设备UID不存在
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
            // 模拟插入成功
            when(deviceMapper.insert(any(Device.class))).thenReturn(1);
            // 模拟查询新创建的设备
            when(deviceMapper.selectById(anyLong())).thenReturn(mockDevice);

            DeviceResponse result = deviceService.createDevice(validCreateRequest);

            assertThat(result).isNotNull();
            assertThat(result.getDeviceUid()).isEqualTo("VALVE_001");
            assertThat(result.getName()).isEqualTo("1号阀门");
            assertThat(result.getType()).isEqualTo("VALVE");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
            verify(deviceMapper, times(1)).insert(any(Device.class));
        }

        @Test
        @DisplayName("设备UID已存在 - 抛出业务异常")
        void createDevice_设备UID已存在_抛出业务异常() {
            // 模拟设备UID已存在
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(mockDevice);

            assertThatThrownBy(() -> deviceService.createDevice(validCreateRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备UID已存在");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
            verify(deviceMapper, never()).insert(any(Device.class));
        }

        @Test
        @DisplayName("设备类型无效 - 抛出业务异常")
        void createDevice_设备类型无效_抛出业务异常() {
            validCreateRequest.setType("INVALID_TYPE");

            assertThatThrownBy(() -> deviceService.createDevice(validCreateRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备类型不合法");

            verify(deviceMapper, never()).selectOne(any(QueryWrapper.class));
            verify(deviceMapper, never()).insert(any(Device.class));
        }

        @Test
        @DisplayName("网络类型无效 - 抛出业务异常")
        void createDevice_网络类型无效_抛出业务异常() {
            validCreateRequest.setNetworkType("INVALID_NETWORK");

            assertThatThrownBy(() -> deviceService.createDevice(validCreateRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("网络类型不合法");

            verify(deviceMapper, never()).selectOne(any(QueryWrapper.class));
            verify(deviceMapper, never()).insert(any(Device.class));
        }

        @Test
        @DisplayName("供电类型无效 - 抛出业务异常")
        void createDevice_供电类型无效_抛出业务异常() {
            validCreateRequest.setPowerType("INVALID_POWER");

            assertThatThrownBy(() -> deviceService.createDevice(validCreateRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("供电类型不合法");

            verify(deviceMapper, never()).selectOne(any(QueryWrapper.class));
            verify(deviceMapper, never()).insert(any(Device.class));
        }
    }

    @Nested
    @DisplayName("设备查询测试")
    class GetDeviceTests {

        @Test
        @DisplayName("根据ID查询设备 - 成功返回设备信息")
        void getDeviceById_正常查询_成功返回设备信息() {
            when(deviceMapper.selectById(1L)).thenReturn(mockDevice);

            DeviceResponse result = deviceService.getDeviceById(1L);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getDeviceUid()).isEqualTo("VALVE_001");

            verify(deviceMapper, times(1)).selectById(1L);
        }

        @Test
        @DisplayName("根据ID查询不存在的设备 - 抛出业务异常")
        void getDeviceById_设备不存在_抛出业务异常() {
            when(deviceMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> deviceService.getDeviceById(999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备不存在");

            verify(deviceMapper, times(1)).selectById(999L);
        }

        @Test
        @DisplayName("根据UID查询设备 - 成功返回设备信息")
        void getDeviceByUid_正常查询_成功返回设备信息() {
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(mockDevice);

            DeviceResponse result = deviceService.getDeviceByUid("VALVE_001");

            assertThat(result).isNotNull();
            assertThat(result.getDeviceUid()).isEqualTo("VALVE_001");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
        }

        @Test
        @DisplayName("根据UID查询不存在的设备 - 抛出业务异常")
        void getDeviceByUid_设备不存在_抛出业务异常() {
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

            assertThatThrownBy(() -> deviceService.getDeviceByUid("NONEXISTENT"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备不存在");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
        }

        @Test
        @DisplayName("获取所有设备 - 成功返回设备列表")
        void getAllDevices_正常查询_成功返回设备列表() {
            List<Device> deviceList = Arrays.asList(mockDevice);
            when(deviceMapper.selectList(null)).thenReturn(deviceList);

            List<DeviceResponse> result = deviceService.getAllDevices();

            assertThat(result).isNotEmpty();
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getDeviceUid()).isEqualTo("VALVE_001");

            verify(deviceMapper, times(1)).selectList(null);
        }

        @Test
        @DisplayName("分页查询设备 - 成功返回分页数据")
        void getDevicePage_正常分页_成功返回分页数据() {
            List<Device> deviceList = Arrays.asList(mockDevice);
            when(deviceMapper.selectList(any(QueryWrapper.class))).thenReturn(deviceList);

            List<DeviceResponse> result = deviceService.getDevicePage(1, 10);

            assertThat(result).isNotEmpty();
            assertThat(result).hasSize(1);

            verify(deviceMapper, times(1)).selectList(any(QueryWrapper.class));
        }

        @Test
        @DisplayName("分页查询参数无效 - 抛出业务异常")
        void getDevicePage_参数无效_抛出业务异常() {
            assertThatThrownBy(() -> deviceService.getDevicePage(0, 10))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("页码必须大于0");

            assertThatThrownBy(() -> deviceService.getDevicePage(1, 0))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("每页数量必须在1-100之间");

            assertThatThrownBy(() -> deviceService.getDevicePage(1, 101))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("每页数量必须在1-100之间");

            verify(deviceMapper, never()).selectList(any(QueryWrapper.class));
        }
    }

    @Nested
    @DisplayName("设备更新测试")
    class UpdateDeviceTests {

        @Test
        @DisplayName("正常更新设备 - 成功返回更新后的设备信息")
        void updateDevice_正常更新_成功返回更新后的设备信息() {
            // 模拟设备存在
            when(deviceMapper.selectById(1L)).thenReturn(mockDevice);
            // 模拟更新成功
            when(deviceMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
            // 模拟查询更新后的设备
            Device updatedDevice = new Device();
            updatedDevice.setId(1L);
            updatedDevice.setName("更新后的设备名称");
            updatedDevice.setStatus("ONLINE");
            when(deviceMapper.selectById(1L)).thenReturn(mockDevice, updatedDevice);

            DeviceResponse result = deviceService.updateDevice(1L, validUpdateRequest);

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);

            verify(deviceMapper, times(2)).selectById(1L);
            verify(deviceMapper, times(1)).update(isNull(), any(UpdateWrapper.class));
        }

        @Test
        @DisplayName("更新不存在的设备 - 抛出业务异常")
        void updateDevice_设备不存在_抛出业务异常() {
            when(deviceMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> deviceService.updateDevice(999L, validUpdateRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备不存在");

            verify(deviceMapper, times(1)).selectById(999L);
            verify(deviceMapper, never()).update(any(), any(UpdateWrapper.class));
        }

        @Test
        @DisplayName("更新设备状态无效 - 抛出业务异常")
        void updateDevice_状态无效_抛出业务异常() {
            when(deviceMapper.selectById(1L)).thenReturn(mockDevice);
            validUpdateRequest.setStatus("INVALID_STATUS");

            assertThatThrownBy(() -> deviceService.updateDevice(1L, validUpdateRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备状态不合法");

            verify(deviceMapper, times(1)).selectById(1L);
            verify(deviceMapper, never()).update(any(), any(UpdateWrapper.class));
        }

        @Test
        @DisplayName("更新设备网络类型无效 - 抛出业务异常")
        void updateDevice_网络类型无效_抛出业务异常() {
            when(deviceMapper.selectById(1L)).thenReturn(mockDevice);
            validUpdateRequest.setNetworkType("INVALID_NETWORK");

            assertThatThrownBy(() -> deviceService.updateDevice(1L, validUpdateRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("网络类型不合法");

            verify(deviceMapper, times(1)).selectById(1L);
            verify(deviceMapper, never()).update(any(), any(UpdateWrapper.class));
        }
    }

    @Nested
    @DisplayName("设备删除测试")
    class DeleteDeviceTests {

        @Test
        @DisplayName("正常删除设备 - 成功删除")
        void deleteDevice_正常删除_成功删除() {
            when(deviceMapper.selectById(1L)).thenReturn(mockDevice);
            when(deviceMapper.deleteById(1L)).thenReturn(1);

            assertThatCode(() -> deviceService.deleteDevice(1L))
                    .doesNotThrowAnyException();

            verify(deviceMapper, times(1)).selectById(1L);
            verify(deviceMapper, times(1)).deleteById(1L);
        }

        @Test
        @DisplayName("删除不存在的设备 - 抛出业务异常")
        void deleteDevice_设备不存在_抛出业务异常() {
            when(deviceMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> deviceService.deleteDevice(999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备不存在");

            verify(deviceMapper, times(1)).selectById(999L);
            verify(deviceMapper, never()).deleteById(anyLong());
        }
    }

    @Nested
    @DisplayName("设备心跳测试")
    class HeartbeatTests {

        @Test
        @DisplayName("正常记录心跳 - 成功更新设备状态")
        void recordHeartbeat_正常记录_成功更新设备状态() {
            // 模拟设备存在
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(mockDevice);
            // 模拟更新设备状态成功
            when(deviceMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);
            // 模拟插入心跳记录成功
            when(heartbeatMapper.insert(any(DeviceHeartbeat.class))).thenReturn(1);
            // 模拟查询更新后的设备
            when(deviceMapper.selectById(1L)).thenReturn(mockDevice);

            DeviceResponse result = deviceService.recordHeartbeat(validHeartbeatRequest);

            assertThat(result).isNotNull();
            assertThat(result.getDeviceUid()).isEqualTo("VALVE_001");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
            verify(deviceMapper, times(1)).update(isNull(), any(UpdateWrapper.class));
            verify(heartbeatMapper, times(1)).insert(any(DeviceHeartbeat.class));
        }

        @Test
        @DisplayName("心跳设备不存在 - 抛出业务异常")
        void recordHeartbeat_设备不存在_抛出业务异常() {
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

            assertThatThrownBy(() -> deviceService.recordHeartbeat(validHeartbeatRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备不存在");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
            verify(deviceMapper, never()).update(any(), any(UpdateWrapper.class));
            verify(heartbeatMapper, never()).insert(any(DeviceHeartbeat.class));
        }

        @Test
        @DisplayName("心跳状态无效 - 抛出业务异常")
        void recordHeartbeat_状态无效_抛出业务异常() {
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(mockDevice);
            validHeartbeatRequest.setStatus("INVALID_STATUS");

            assertThatThrownBy(() -> deviceService.recordHeartbeat(validHeartbeatRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备状态不合法");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
            verify(deviceMapper, never()).update(any(), any(UpdateWrapper.class));
            verify(heartbeatMapper, never()).insert(any(DeviceHeartbeat.class));
        }
    }

    @Nested
    @DisplayName("设备命令查询测试")
    class DeviceCommandTests {

        @Test
        @DisplayName("查询设备命令 - 成功返回命令列表")
        void getCommandsByDeviceUid_正常查询_成功返回命令列表() {
            // 模拟设备存在
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(mockDevice);
            // 模拟命令查询
            List<DeviceCommand> commandList = Arrays.asList(mockCommand);
            when(commandMapper.selectList(any(QueryWrapper.class))).thenReturn(commandList);

            List<DeviceCommandResponse> result = deviceService.getCommandsByDeviceUid("VALVE_001");

            assertThat(result).isNotEmpty();
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getCommandType()).isEqualTo("IRRIGATION_START");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
            verify(commandMapper, times(1)).selectList(any(QueryWrapper.class));
        }

        @Test
        @DisplayName("查询不存在设备的命令 - 抛出业务异常")
        void getCommandsByDeviceUid_设备不存在_抛出业务异常() {
            when(deviceMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

            assertThatThrownBy(() -> deviceService.getCommandsByDeviceUid("NONEXISTENT"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("设备不存在");

            verify(deviceMapper, times(1)).selectOne(any(QueryWrapper.class));
            verify(commandMapper, never()).selectList(any(QueryWrapper.class));
        }
    }
}