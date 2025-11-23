package com.strawberry.irrigation.module_device.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.irrigation.common.exception.BusinessException;
import com.strawberry.irrigation.module_device.dto.*;
import com.strawberry.irrigation.module_device.entity.Device;
import com.strawberry.irrigation.module_device.entity.DeviceCommand;
import com.strawberry.irrigation.module_device.service.DeviceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

/**
 * 设备管理控制器测试类
 * 测试设备管理相关的REST API接口
 * 
 * 测试覆盖范围：
 * 1. 设备创建接口测试
 * 2. 设备查询接口测试 
 * 3. 设备更新接口测试
 * 4. 设备删除接口测试
 * 5. 设备心跳接口测试
 * 6. 设备命令查询接口测试
 * 7. 参数校验测试
 * 8. 异常处理测试
 * 9. 边界条件测试
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "jwt.secret=test-jwt-secret-key-for-controller-testing-only",
    "jwt.issuer=smart-irrigation-test",
    "jwt.access-token.expires-in-minutes=60",
    "jwt.refresh-token.expires-in-days=7"
})
@DisplayName("设备管理控制器测试")
class DeviceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DeviceService deviceService;

    private DeviceCreateRequest validCreateRequest;
    private DeviceUpdateRequest validUpdateRequest;
    private DeviceResponse mockDeviceResponse;
    private HeartbeatRequest validHeartbeatRequest;
    private DeviceCommandResponse mockCommandResponse;

    @BeforeEach
    void setUp() {
        // 设置有效的设备创建请求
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

        // 设置有效的设备更新请求
        validUpdateRequest = new DeviceUpdateRequest();
        validUpdateRequest.setName("更新后的设备名称");
        validUpdateRequest.setStatus("ONLINE");
        validUpdateRequest.setZoneName("B区");
        validUpdateRequest.setLocation("温室B-1");
        validUpdateRequest.setRemark("更新后的备注");

        // 设置模拟的设备响应
        Device mockDevice = new Device();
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
        
        mockDeviceResponse = new DeviceResponse(mockDevice);

        // 设置有效的心跳请求
        validHeartbeatRequest = new HeartbeatRequest();
        validHeartbeatRequest.setDeviceUid("VALVE_001");
        validHeartbeatRequest.setStatus("ONLINE");
        validHeartbeatRequest.setRssi(-45);
        validHeartbeatRequest.setVoltage(12.5);
        validHeartbeatRequest.setPayload("{\"temperature\": 25.6, \"humidity\": 60.2}");

        // 设置模拟的命令响应
        DeviceCommand mockCommand = new DeviceCommand();
        mockCommand.setId(1L);
        mockCommand.setDeviceId(1L);
        mockCommand.setCommandType("IRRIGATION_START");
        mockCommand.setStatus("COMPLETED");
        mockCommand.setRequestedAt(OffsetDateTime.now());
        
        mockCommandResponse = new DeviceCommandResponse(mockCommand);
    }

    @Nested
    @DisplayName("设备创建接口测试")
    class CreateDeviceTests {

        @Test
        @DisplayName("正常创建设备 - 返回201状态码")
        void createDevice_正常创建_返回201状态码() throws Exception {
            when(deviceService.createDevice(any(DeviceCreateRequest.class)))
                    .thenReturn(mockDeviceResponse);

            mockMvc.perform(post("/api/devices")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andDo(print())
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.deviceUid").value("VALVE_001"))
                    .andExpect(jsonPath("$.data.name").value("1号阀门"));

            verify(deviceService, times(1)).createDevice(any(DeviceCreateRequest.class));
        }

        @Test
        @DisplayName("设备UID为空 - 返回400状态码")
        void createDevice_设备UID为空_返回400状态码() throws Exception {
            validCreateRequest.setDeviceUid(null);

            mockMvc.perform(post("/api/devices")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest());

            verify(deviceService, never()).createDevice(any(DeviceCreateRequest.class));
        }

        @Test
        @DisplayName("设备名称为空 - 返回400状态码")
        void createDevice_设备名称为空_返回400状态码() throws Exception {
            validCreateRequest.setName(null);

            mockMvc.perform(post("/api/devices")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest());

            verify(deviceService, never()).createDevice(any(DeviceCreateRequest.class));
        }

        @Test
        @DisplayName("设备类型无效 - 返回400状态码")
        void createDevice_设备类型无效_返回400状态码() throws Exception {
            validCreateRequest.setType("INVALID_TYPE");

            mockMvc.perform(post("/api/devices")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest());

            verify(deviceService, never()).createDevice(any(DeviceCreateRequest.class));
        }

        @Test
        @DisplayName("设备UID已存在 - 返回400状态码")
        void createDevice_设备UID已存在_返回400状态码() throws Exception {
            when(deviceService.createDevice(any(DeviceCreateRequest.class)))
                    .thenThrow(new BusinessException(400, "设备UID已存在"));

            mockMvc.perform(post("/api/devices")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("设备UID已存在"));

            verify(deviceService, times(1)).createDevice(any(DeviceCreateRequest.class));
        }
    }

    @Nested
    @DisplayName("设备查询接口测试")
    class GetDeviceTests {

        @Test
        @DisplayName("根据ID查询设备 - 成功返回设备信息")
        void getDeviceById_正常查询_返回设备信息() throws Exception {
            when(deviceService.getDeviceById(1L)).thenReturn(mockDeviceResponse);

            mockMvc.perform(get("/api/devices/1"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.deviceUid").value("VALVE_001"));

            verify(deviceService, times(1)).getDeviceById(1L);
        }

        @Test
        @DisplayName("根据ID查询不存在的设备 - 返回400状态码")
        void getDeviceById_设备不存在_返回400状态码() throws Exception {
            when(deviceService.getDeviceById(999L))
                    .thenThrow(new BusinessException(400, "设备不存在"));

            mockMvc.perform(get("/api/devices/999"))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("设备不存在"));

            verify(deviceService, times(1)).getDeviceById(999L);
        }

        @Test
        @DisplayName("根据UID查询设备 - 成功返回设备信息")
        void getDeviceByUid_正常查询_返回设备信息() throws Exception {
            when(deviceService.getDeviceByUid("VALVE_001")).thenReturn(mockDeviceResponse);

            mockMvc.perform(get("/api/devices/uid/VALVE_001"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.deviceUid").value("VALVE_001"));

            verify(deviceService, times(1)).getDeviceByUid("VALVE_001");
        }

        @Test
        @DisplayName("获取所有设备列表 - 成功返回设备列表")
        void getAllDevices_正常查询_返回设备列表() throws Exception {
            List<DeviceResponse> deviceList = Arrays.asList(mockDeviceResponse);
            when(deviceService.getAllDevices()).thenReturn(deviceList);

            mockMvc.perform(get("/api/devices"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[0].deviceUid").value("VALVE_001"));

            verify(deviceService, times(1)).getAllDevices();
        }

        @Test
        @DisplayName("分页查询设备 - 成功返回分页数据")
        void getDevicePage_正常分页_返回分页数据() throws Exception {
            List<DeviceResponse> deviceList = Arrays.asList(mockDeviceResponse);
            when(deviceService.getDevicePage(1, 10)).thenReturn(deviceList);

            mockMvc.perform(get("/api/devices/page")
                    .param("page", "1")
                    .param("size", "10"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray());

            verify(deviceService, times(1)).getDevicePage(1, 10);
        }

        @Test
        @DisplayName("分页查询设备传入无效参数 - 返回400状态码")
        void getDevicePage_无效参数_返回400状态码() throws Exception {
            mockMvc.perform(get("/api/devices/page")
                    .param("page", "0")
                    .param("size", "0"))
                    .andDo(print())
                    .andExpect(status().isBadRequest());

            verify(deviceService, never()).getDevicePage(anyInt(), anyInt());
        }

        @Test
        @DisplayName("分页查询设备默认参数 - 返回分页数据")
        void getDevicePage_默认参数_返回分页数据() throws Exception {
            List<DeviceResponse> deviceList = Arrays.asList(mockDeviceResponse);
            when(deviceService.getDevicePage(1, 10)).thenReturn(deviceList);

            mockMvc.perform(get("/api/devices/page"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray());

            verify(deviceService, times(1)).getDevicePage(1, 10);
        }

        @Test
        @DisplayName("分页查询设备页大小超范围 - 返回400状态码")
        void getDevicePage_页大小超范围_返回400状态码() throws Exception {
            when(deviceService.getDevicePage(1, 101))
                    .thenThrow(new BusinessException(400, "每页数量必须在1-100之间"));

            mockMvc.perform(get("/api/devices/page")
                    .param("page", "1")
                    .param("size", "101"))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("每页数量必须在1-100之间"));

            verify(deviceService, times(1)).getDevicePage(1, 101);
        }
    }

    @Nested
    @DisplayName("设备更新接口测试")
    class UpdateDeviceTests {

        @Test
        @DisplayName("正常更新设备 - 返回200状态码")
        void updateDevice_正常更新_返回200状态码() throws Exception {
            Device updatedDevice = new Device();
            updatedDevice.setId(1L);
            updatedDevice.setName("更新后的设备名称");
            updatedDevice.setStatus("ONLINE");
            
            DeviceResponse updatedResponse = new DeviceResponse(updatedDevice);

            when(deviceService.updateDevice(eq(1L), any(DeviceUpdateRequest.class)))
                    .thenReturn(updatedResponse);

            mockMvc.perform(put("/api/devices/1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validUpdateRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.name").value("更新后的设备名称"));

            verify(deviceService, times(1)).updateDevice(eq(1L), any(DeviceUpdateRequest.class));
        }

        @Test
        @DisplayName("更新不存在的设备 - 返回400状态码")
        void updateDevice_设备不存在_返回400状态码() throws Exception {
            when(deviceService.updateDevice(eq(999L), any(DeviceUpdateRequest.class)))
                    .thenThrow(new BusinessException(400, "设备不存在"));

            mockMvc.perform(put("/api/devices/999")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validUpdateRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("设备不存在"));

            verify(deviceService, times(1)).updateDevice(eq(999L), any(DeviceUpdateRequest.class));
        }

        @Test
        @DisplayName("更新设备状态无效 - 返回400状态码")
        void updateDevice_状态无效_返回400状态码() throws Exception {
            validUpdateRequest.setStatus("INVALID_STATUS");

            mockMvc.perform(put("/api/devices/1")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validUpdateRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest());

            verify(deviceService, never()).updateDevice(anyLong(), any(DeviceUpdateRequest.class));
        }
    }

    @Nested
    @DisplayName("设备删除接口测试")
    class DeleteDeviceTests {

        @Test
        @DisplayName("正常删除设备 - 返回200状态码")
        void deleteDevice_正常删除_返回200状态码() throws Exception {
            doNothing().when(deviceService).deleteDevice(1L);

            mockMvc.perform(delete("/api/devices/1"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").value(true));

            verify(deviceService, times(1)).deleteDevice(1L);
        }

        @Test
        @DisplayName("删除不存在的设备 - 返回400状态码")
        void deleteDevice_设备不存在_返回400状态码() throws Exception {
            doThrow(new BusinessException(400, "设备不存在"))
                    .when(deviceService).deleteDevice(999L);

            mockMvc.perform(delete("/api/devices/999"))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("设备不存在"));

            verify(deviceService, times(1)).deleteDevice(999L);
        }
    }

    @Nested
    @DisplayName("设备心跳接口测试")
    class HeartbeatTests {

        @Test
        @DisplayName("正常记录心跳 - 返回200状态码")
        void recordHeartbeat_正常记录_返回200状态码() throws Exception {
            when(deviceService.recordHeartbeat(any(HeartbeatRequest.class)))
                    .thenReturn(mockDeviceResponse);

            mockMvc.perform(post("/api/devices/heartbeats")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validHeartbeatRequest)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.deviceUid").value("VALVE_001"));

            verify(deviceService, times(1)).recordHeartbeat(any(HeartbeatRequest.class));
        }

        @Test
        @DisplayName("心跳设备UID为空 - 返回400状态码")
        void recordHeartbeat_设备UID为空_返回400状态码() throws Exception {
            validHeartbeatRequest.setDeviceUid(null);

            mockMvc.perform(post("/api/devices/heartbeats")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validHeartbeatRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest());

            verify(deviceService, never()).recordHeartbeat(any(HeartbeatRequest.class));
        }

        @Test
        @DisplayName("心跳设备不存在 - 返回400状态码")
        void recordHeartbeat_设备不存在_返回400状态码() throws Exception {
            when(deviceService.recordHeartbeat(any(HeartbeatRequest.class)))
                    .thenThrow(new BusinessException(400, "设备不存在"));

            mockMvc.perform(post("/api/devices/heartbeats")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validHeartbeatRequest)))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("设备不存在"));

            verify(deviceService, times(1)).recordHeartbeat(any(HeartbeatRequest.class));
        }
    }

    @Nested
    @DisplayName("设备命令查询接口测试")
    class DeviceCommandTests {

        @Test
        @DisplayName("查询设备命令列表 - 成功返回命令列表")
        void getCommandsByDeviceUid_正常查询_返回命令列表() throws Exception {
            List<DeviceCommandResponse> commandList = Arrays.asList(mockCommandResponse);
            when(deviceService.getCommandsByDeviceUid("VALVE_001")).thenReturn(commandList);

            mockMvc.perform(get("/api/devices/VALVE_001/commands"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[0].commandType").value("IRRIGATION_START"));

            verify(deviceService, times(1)).getCommandsByDeviceUid("VALVE_001");
        }

        @Test
        @DisplayName("查询不存在设备的命令 - 返回400状态码")
        void getCommandsByDeviceUid_设备不存在_返回400状态码() throws Exception {
            when(deviceService.getCommandsByDeviceUid("NONEXISTENT"))
                    .thenThrow(new BusinessException(400, "设备不存在"));

            mockMvc.perform(get("/api/devices/NONEXISTENT/commands"))
                    .andDo(print())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("设备不存在"));

            verify(deviceService, times(1)).getCommandsByDeviceUid("NONEXISTENT");
        }
    }
}