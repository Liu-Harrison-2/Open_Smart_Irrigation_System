package com.strawberry.irrigation.module_device.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.irrigation.BaseTestContainersTest;
import com.strawberry.irrigation.module_device.dto.DeviceCreateRequest;
import com.strawberry.irrigation.module_device.dto.DeviceResponse;
import com.strawberry.irrigation.module_device.dto.DeviceUpdateRequest;
import com.strawberry.irrigation.module_device.dto.HeartbeatRequest;
import com.strawberry.irrigation.module_device.entity.Device;
import com.strawberry.irrigation.module_device.service.DeviceService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 设备管理模块TestContainers集成测试
 * 
 * 使用真实PostgreSQL数据库测试：
 * 1. 设备表的PostgreSQL触发器自动更新updated_at字段
 * 2. 设备心跳记录的TIMESTAMPTZ字段处理
 * 3. 完整的设备管理业务流程
 * 4. 数据库约束和触发器的正确执行
 */
@AutoConfigureMockMvc
@DisplayName("设备管理模块TestContainers集成测试")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DeviceManagementTestContainersTest extends BaseTestContainersTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DeviceService deviceService;

    private static DeviceCreateRequest testDeviceCreateRequest;
    private static Long createdDeviceId;

    @BeforeAll
    static void setUpClass() {
        testDeviceCreateRequest = new DeviceCreateRequest();
        testDeviceCreateRequest.setDeviceUid("TC_DEV_001");
        testDeviceCreateRequest.setName("TestContainers测试设备");
        testDeviceCreateRequest.setType("SENSOR");
        testDeviceCreateRequest.setZoneName("TestContainers测试区域");
        testDeviceCreateRequest.setLocation("TestContainers测试位置");
        testDeviceCreateRequest.setInstallPoint("TestContainers安装点");
        testDeviceCreateRequest.setFirmwareVersion("v2.0.0-tc");
        testDeviceCreateRequest.setNetworkType("WIFI");
        testDeviceCreateRequest.setPowerType("BATTERY");
        testDeviceCreateRequest.setRemark("TestContainers集成测试设备");
    }

    @Test
    @Order(1)
    @DisplayName("TestContainers环境 - 创建设备并验证时间戳")
    void testContainers_01_createDeviceWithTimestamps() throws Exception {
        OffsetDateTime beforeCreate = OffsetDateTime.now();
        
        String response = mockMvc.perform(post("/api/devices")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(testDeviceCreateRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.deviceUid", is("TC_DEV_001")))
                .andExpect(jsonPath("$.data.name", is("TestContainers测试设备")))
                .andExpect(jsonPath("$.data.createdAt", notNullValue()))
                .andExpect(jsonPath("$.data.updatedAt", notNullValue()))
                .andReturn().getResponse().getContentAsString();

        // 解析响应获取设备ID
        DeviceResponse deviceResponse = objectMapper.readTree(response).get("data").traverse(objectMapper).readValueAs(DeviceResponse.class);
        createdDeviceId = deviceResponse.getId();
        
        OffsetDateTime afterCreate = OffsetDateTime.now();

        // 验证时间戳是否在合理范围内（PostgreSQL触发器自动设置）
        assertThat(deviceResponse.getCreatedAt()).isBetween(beforeCreate.minusSeconds(5), afterCreate.plusSeconds(5));
        assertThat(deviceResponse.getUpdatedAt()).isBetween(beforeCreate.minusSeconds(5), afterCreate.plusSeconds(5));
        
        // 验证created_at和updated_at初始时相等
        assertThat(deviceResponse.getCreatedAt()).isEqualTo(deviceResponse.getUpdatedAt());
    }

    @Test
    @Order(2)
    @DisplayName("TestContainers环境 - 更新设备并验证updated_at自动更新")
    void testContainers_02_updateDeviceAndVerifyTimestamp() throws Exception {
        // 获取更新前的设备信息
        DeviceResponse deviceBeforeUpdate = deviceService.getDeviceById(createdDeviceId);
        OffsetDateTime originalUpdatedAt = deviceBeforeUpdate.getUpdatedAt();
        
        // 等待1秒确保时间戳有差异
        Thread.sleep(1000);
        
        DeviceUpdateRequest updateRequest = new DeviceUpdateRequest();
        updateRequest.setName("TestContainers更新后设备");
        updateRequest.setStatus("ONLINE");
        updateRequest.setRemark("TestContainers集成测试 - 已更新");

        OffsetDateTime beforeUpdate = OffsetDateTime.now();
        
        mockMvc.perform(put("/api/devices/{id}", createdDeviceId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.name", is("TestContainers更新后设备")))
                .andExpect(jsonPath("$.data.status", is("ONLINE")))
                .andExpect(jsonPath("$.data.remark", is("TestContainers集成测试 - 已更新")))
                .andExpect(jsonPath("$.data.updatedAt", notNullValue()));

        OffsetDateTime afterUpdate = OffsetDateTime.now();

        // 验证updated_at被PostgreSQL触发器自动更新
        DeviceResponse deviceAfterUpdate = deviceService.getDeviceById(createdDeviceId);
        
        // created_at应该保持不变
        assertThat(deviceAfterUpdate.getCreatedAt()).isEqualTo(deviceBeforeUpdate.getCreatedAt());
        
        // updated_at应该被触发器自动更新
        assertThat(deviceAfterUpdate.getUpdatedAt()).isAfter(originalUpdatedAt);
        assertThat(deviceAfterUpdate.getUpdatedAt()).isBetween(beforeUpdate.minusSeconds(5), afterUpdate.plusSeconds(5));
    }

    @Test
    @Order(3)
    @DisplayName("TestContainers环境 - 记录设备心跳并验证时间戳")
    void testContainers_03_recordHeartbeatWithTimestamp() throws Exception {
        HeartbeatRequest heartbeatRequest = new HeartbeatRequest();
        heartbeatRequest.setDeviceUid("TC_DEV_001");
        heartbeatRequest.setStatus("ONLINE");
        heartbeatRequest.setRssi(-65);
        heartbeatRequest.setVoltage(12.5);
        heartbeatRequest.setPayload("{\"temperature\": 25.5, \"humidity\": 60.0}");

        OffsetDateTime beforeHeartbeat = OffsetDateTime.now();
        
        mockMvc.perform(post("/api/devices/heartbeats")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(heartbeatRequest)))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.lastHeartbeat", notNullValue()));

        OffsetDateTime afterHeartbeat = OffsetDateTime.now();

        // 验证设备的last_heartbeat字段被更新
        DeviceResponse device = deviceService.getDeviceById(createdDeviceId);
        assertThat(device.getLastHeartbeat()).isBetween(beforeHeartbeat.minusSeconds(5), afterHeartbeat.plusSeconds(5));
    }

    @Test
    @Order(4)
    @DisplayName("TestContainers环境 - 验证PostgreSQL TIMESTAMPTZ字段")
    void testContainers_04_verifyTimestamptzFields() throws Exception {
        DeviceResponse device = deviceService.getDeviceById(createdDeviceId);
        
        // 验证时间戳字段不为空
        assertThat(device.getCreatedAt()).isNotNull();
        assertThat(device.getUpdatedAt()).isNotNull();
        assertThat(device.getLastHeartbeat()).isNotNull();
        
        // 验证时间戳包含时区信息（OffsetDateTime）
        assertThat(device.getCreatedAt()).isInstanceOf(OffsetDateTime.class);
        assertThat(device.getUpdatedAt()).isInstanceOf(OffsetDateTime.class);
        assertThat(device.getLastHeartbeat()).isInstanceOf(OffsetDateTime.class);
        
        // 验证时间戳的时区信息
        assertThat(device.getCreatedAt().getOffset()).isNotNull();
        assertThat(device.getUpdatedAt().getOffset()).isNotNull();
        assertThat(device.getLastHeartbeat().getOffset()).isNotNull();
    }

    @Test
    @Order(5)
    @DisplayName("TestContainers环境 - 删除设备")
    void testContainers_05_deleteDevice() throws Exception {
        mockMvc.perform(delete("/api/devices/{id}", createdDeviceId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        // 验证设备已删除
        mockMvc.perform(get("/api/devices/{id}", createdDeviceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("TestContainers环境 - 验证预置测试设备数据")
    void testContainers_verifyPreloadedDevices() throws Exception {
        // 验证测试数据已正确加载
        mockMvc.perform(get("/api/devices"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(greaterThan(0))));
        
        // 验证预置的测试设备存在
        mockMvc.perform(get("/api/devices/uid/DEV001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.deviceUid", is("DEV001")))
                .andExpect(jsonPath("$.data.name", is("网关设备1")));
    }
}