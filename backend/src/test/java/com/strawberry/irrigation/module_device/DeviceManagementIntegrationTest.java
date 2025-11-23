package com.strawberry.irrigation.module_device;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.irrigation.module_device.dto.*;
import com.strawberry.irrigation.module_device.entity.Device;
import com.strawberry.irrigation.module_device.service.DeviceService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 设备管理模块集成测试
 * 测试设备管理模块的完整功能流程
 * 
 * 测试覆盖范围：
 * 1. 设备完整生命周期管理（创建、查询、更新、删除）
 * 2. 设备心跳处理流程
 * 3. 设备命令查询功能
 * 4. API接口与业务逻辑集成
 * 5. 数据库事务处理
 * 6. 端到端异常场景测试
 * 7. 参数验证集成测试
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("设备管理模块集成测试")
class DeviceManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DeviceService deviceService;

    private DeviceCreateRequest validCreateRequest;
    private DeviceUpdateRequest validUpdateRequest;
    private HeartbeatRequest validHeartbeatRequest;

    @BeforeEach
    void setUp() {
        // 设置有效的创建请求
        validCreateRequest = new DeviceCreateRequest();
        validCreateRequest.setDeviceUid("TEST_VALVE_001");
        validCreateRequest.setName("测试阀门设备");
        validCreateRequest.setType("VALVE");
        validCreateRequest.setZoneName("测试区域A");
        validCreateRequest.setLocation("测试温室A-1");
        validCreateRequest.setInstallPoint("测试主管道");
        validCreateRequest.setNetworkType("WIFI");
        validCreateRequest.setPowerType("AC");
        validCreateRequest.setRemark("集成测试设备");

        // 设置有效的更新请求
        validUpdateRequest = new DeviceUpdateRequest();
        validUpdateRequest.setName("更新后的测试设备");
        validUpdateRequest.setStatus("ONLINE");
        validUpdateRequest.setZoneName("测试区域B");
        validUpdateRequest.setLocation("测试温室B-1");
        validUpdateRequest.setRemark("更新后的集成测试设备");

        // 设置有效的心跳请求
        validHeartbeatRequest = new HeartbeatRequest();
        validHeartbeatRequest.setDeviceUid("TEST_VALVE_001");
        validHeartbeatRequest.setStatus("ONLINE");
        validHeartbeatRequest.setRssi(-50);
        validHeartbeatRequest.setVoltage(12.0);
        validHeartbeatRequest.setPayload("{\"temperature\": 26.5, \"humidity\": 65.3, \"pressure\": 1013.25}");
    }

    @Nested
    @DisplayName("设备生命周期管理集成测试")
    class DeviceLifecycleIntegrationTests {

        @Test
        @DisplayName("完整设备生命周期 - 创建、查询、更新、删除")
        void deviceLifecycle_完整流程_成功执行() throws Exception {
            // 1. 创建设备
            String createResponse = mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.deviceUid").value("TEST_VALVE_001"))
                    .andExpect(jsonPath("$.data.name").value("测试阀门设备"))
                    .andExpect(jsonPath("$.data.type").value("VALVE"))
                    .andExpect(jsonPath("$.data.status").value("OFFLINE"))
                    .andReturn().getResponse().getContentAsString();

            // 解析创建响应获取设备ID
            Map<String, Object> createResult = objectMapper.readValue(createResponse, Map.class);
            Map<String, Object> deviceData = (Map<String, Object>) createResult.get("data");
            Long deviceId = Long.valueOf(deviceData.get("id").toString());

            // 2. 根据ID查询设备
            mockMvc.perform(get("/api/devices/{id}", deviceId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(deviceId))
                    .andExpect(jsonPath("$.data.deviceUid").value("TEST_VALVE_001"))
                    .andExpect(jsonPath("$.data.name").value("测试阀门设备"));

            // 3. 根据UID查询设备
            mockMvc.perform(get("/api/devices/uid/{uid}", "TEST_VALVE_001"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.deviceUid").value("TEST_VALVE_001"));

            // 4. 更新设备
            mockMvc.perform(put("/api/devices/{id}", deviceId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.name").value("更新后的测试设备"))
                    .andExpect(jsonPath("$.data.status").value("ONLINE"));

            // 5. 验证更新后的设备信息
            mockMvc.perform(get("/api/devices/{id}", deviceId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.name").value("更新后的测试设备"))
                    .andExpect(jsonPath("$.data.status").value("ONLINE"))
                    .andExpect(jsonPath("$.data.zoneName").value("测试区域B"));

            // 6. 删除设备
            mockMvc.perform(delete("/api/devices/{id}", deviceId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            // 7. 验证设备已删除
            mockMvc.perform(get("/api/devices/{id}", deviceId))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备不存在"));
        }

        @Test
        @DisplayName("获取所有设备 - 包含创建的测试设备")
        void getAllDevices_包含测试设备_成功返回列表() throws Exception {
            // 先创建一个测试设备
            DeviceResponse createdDevice = deviceService.createDevice(validCreateRequest);

            // 获取所有设备
            mockMvc.perform(get("/api/devices"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[?(@.deviceUid == 'TEST_VALVE_001')]").exists());
        }

        @Test
        @DisplayName("分页查询设备 - 正确返回分页数据")
        void getDevicePage_正确分页_成功返回数据() throws Exception {
            // 先创建测试设备
            deviceService.createDevice(validCreateRequest);

            // 分页查询
            mockMvc.perform(get("/api/devices/page")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray());
        }
    }

    @Nested
    @DisplayName("设备心跳处理集成测试")
    class HeartbeatIntegrationTests {

        @Test
        @DisplayName("设备心跳处理 - 成功更新设备状态")
        void recordHeartbeat_正常心跳_成功更新状态() throws Exception {
            // 先创建设备
            DeviceResponse createdDevice = deviceService.createDevice(validCreateRequest);

            // 发送心跳
            mockMvc.perform(post("/api/devices/heartbeats")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validHeartbeatRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.deviceUid").value("TEST_VALVE_001"))
                    .andExpect(jsonPath("$.data.status").value("ONLINE"));

            // 验证设备状态已更新
            mockMvc.perform(get("/api/devices/{id}", createdDevice.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("ONLINE"));
        }

        @Test
        @DisplayName("不存在设备的心跳 - 返回错误信息")
        void recordHeartbeat_设备不存在_返回错误() throws Exception {
            HeartbeatRequest nonExistentRequest = new HeartbeatRequest();
            nonExistentRequest.setDeviceUid("NONEXISTENT_DEVICE");
            nonExistentRequest.setStatus("ONLINE");
            nonExistentRequest.setRssi(-60);
            nonExistentRequest.setVoltage(11.5);

            mockMvc.perform(post("/api/devices/heartbeats")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(nonExistentRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备不存在"));
        }

        @Test
        @DisplayName("心跳参数验证 - 无效状态")
        void recordHeartbeat_无效状态_参数验证失败() throws Exception {
            // 先创建设备
            deviceService.createDevice(validCreateRequest);

            validHeartbeatRequest.setStatus("INVALID_STATUS");

            mockMvc.perform(post("/api/devices/heartbeats")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validHeartbeatRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备状态不合法"));
        }
    }

    @Nested
    @DisplayName("设备命令查询集成测试")
    class DeviceCommandIntegrationTests {

        @Test
        @DisplayName("查询设备命令 - 正常返回命令列表")
        void getDeviceCommands_正常查询_返回命令列表() throws Exception {
            // 先创建设备
            deviceService.createDevice(validCreateRequest);

            // 查询设备命令
            mockMvc.perform(get("/api/devices/{uid}/commands", "TEST_VALVE_001"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray());
        }

        @Test
        @DisplayName("查询不存在设备的命令 - 返回错误信息")
        void getDeviceCommands_设备不存在_返回错误() throws Exception {
            mockMvc.perform(get("/api/devices/{uid}/commands", "NONEXISTENT_DEVICE"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备不存在"));
        }
    }

    @Nested
    @DisplayName("参数验证集成测试")
    class ValidationIntegrationTests {

        @Test
        @DisplayName("创建设备参数验证 - 缺少必填字段")
        void createDevice_缺少必填字段_参数验证失败() throws Exception {
            DeviceCreateRequest invalidRequest = new DeviceCreateRequest();
            // 不设置任何字段

            mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("创建设备参数验证 - 设备UID格式无效")
        void createDevice_设备UID格式无效_参数验证失败() throws Exception {
            validCreateRequest.setDeviceUid(""); // 空字符串

            mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("创建设备参数验证 - 设备名称过长")
        void createDevice_设备名称过长_参数验证失败() throws Exception {
            validCreateRequest.setName("a".repeat(101)); // 超过100字符

            mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("更新设备参数验证 - 无效的设备状态")
        void updateDevice_无效状态_参数验证失败() throws Exception {
            // 先创建设备
            DeviceResponse createdDevice = deviceService.createDevice(validCreateRequest);

            validUpdateRequest.setStatus("INVALID_STATUS");

            mockMvc.perform(put("/api/devices/{id}", createdDevice.getId())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备状态不合法"));
        }

        @Test
        @DisplayName("心跳参数验证 - 缺少设备UID")
        void recordHeartbeat_缺少设备UID_参数验证失败() throws Exception {
            validHeartbeatRequest.setDeviceUid(null);

            mockMvc.perform(post("/api/devices/heartbeats")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validHeartbeatRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("心跳参数验证 - 电压值超出范围")
        void recordHeartbeat_电压超出范围_参数验证失败() throws Exception {
            // 先创建设备
            deviceService.createDevice(validCreateRequest);

            validHeartbeatRequest.setVoltage(-1.0); // 负值

            mockMvc.perform(post("/api/devices/heartbeats")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validHeartbeatRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }
    }

    @Nested
    @DisplayName("异常场景集成测试")
    class ExceptionScenarioIntegrationTests {

        @Test
        @DisplayName("重复创建设备 - 设备UID冲突")
        void createDevice_重复UID_返回冲突错误() throws Exception {
            // 先创建一个设备
            deviceService.createDevice(validCreateRequest);

            // 尝试创建相同UID的设备
            mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validCreateRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备UID已存在"));
        }

        @Test
        @DisplayName("查询不存在的设备 - 返回404错误")
        void getDevice_不存在的ID_返回404错误() throws Exception {
            mockMvc.perform(get("/api/devices/{id}", 99999L))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备不存在"));
        }

        @Test
        @DisplayName("更新不存在的设备 - 返回404错误")
        void updateDevice_不存在的ID_返回404错误() throws Exception {
            mockMvc.perform(put("/api/devices/{id}", 99999L)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validUpdateRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备不存在"));
        }

        @Test
        @DisplayName("删除不存在的设备 - 返回404错误")
        void deleteDevice_不存在的ID_返回404错误() throws Exception {
            mockMvc.perform(delete("/api/devices/{id}", 99999L))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("设备不存在"));
        }

        @Test
        @DisplayName("分页参数异常 - 页码为0")
        void getDevicePage_页码为0_返回参数错误() throws Exception {
            mockMvc.perform(get("/api/devices/page")
                            .param("page", "0")
                            .param("size", "10"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("页码必须大于0"));
        }

        @Test
        @DisplayName("分页参数异常 - 每页数量超出限制")
        void getDevicePage_每页数量超限_返回参数错误() throws Exception {
            mockMvc.perform(get("/api/devices/page")
                            .param("page", "1")
                            .param("size", "101"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("每页数量必须在1-100之间"));
        }
    }

    @Nested
    @DisplayName("业务逻辑集成测试")
    class BusinessLogicIntegrationTests {

        @Test
        @DisplayName("设备状态变更流程 - 从离线到在线")
        void deviceStatusChange_离线到在线_状态正确更新() throws Exception {
            // 创建设备（默认离线状态）
            DeviceResponse createdDevice = deviceService.createDevice(validCreateRequest);
            assertThat(createdDevice.getStatus()).isEqualTo("OFFLINE");

            // 通过心跳将设备状态更新为在线
            mockMvc.perform(post("/api/devices/heartbeats")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validHeartbeatRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value("ONLINE"));

            // 验证设备状态已更新
            DeviceResponse updatedDevice = deviceService.getDeviceById(createdDevice.getId());
            assertThat(updatedDevice.getStatus()).isEqualTo("ONLINE");
        }

        @Test
        @DisplayName("设备类型验证 - 支持的设备类型")
        void deviceTypeValidation_支持的类型_创建成功() throws Exception {
            String[] supportedTypes = {"VALVE", "SENSOR", "PUMP", "CONTROLLER"};

            for (String type : supportedTypes) {
                DeviceCreateRequest request = new DeviceCreateRequest();
                request.setDeviceUid("TEST_" + type + "_001");
                request.setName("测试" + type + "设备");
                request.setType(type);
                request.setZoneName("测试区域");
                request.setLocation("测试位置");
                request.setInstallPoint("测试安装点");
                request.setNetworkType("WIFI");
                request.setPowerType("AC");

                mockMvc.perform(post("/api/devices")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.success").value(true))
                        .andExpect(jsonPath("$.data.type").value(type));
            }
        }

        @Test
        @DisplayName("网络类型验证 - 支持的网络类型")
        void networkTypeValidation_支持的类型_创建成功() throws Exception {
            String[] supportedNetworkTypes = {"WIFI", "ETHERNET", "LORA", "ZIGBEE"};

            for (String networkType : supportedNetworkTypes) {
                DeviceCreateRequest request = new DeviceCreateRequest();
                request.setDeviceUid("TEST_NET_" + networkType + "_001");
                request.setName("测试网络设备");
                request.setType("SENSOR");
                request.setZoneName("测试区域");
                request.setLocation("测试位置");
                request.setInstallPoint("测试安装点");
                request.setNetworkType(networkType);
                request.setPowerType("AC");

                mockMvc.perform(post("/api/devices")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.success").value(true))
                        .andExpect(jsonPath("$.data.networkType").value(networkType));
            }
        }

        @Test
        @DisplayName("供电类型验证 - 支持的供电类型")
        void powerTypeValidation_支持的类型_创建成功() throws Exception {
            String[] supportedPowerTypes = {"AC", "DC", "BATTERY", "SOLAR"};

            for (String powerType : supportedPowerTypes) {
                DeviceCreateRequest request = new DeviceCreateRequest();
                request.setDeviceUid("TEST_PWR_" + powerType + "_001");
                request.setName("测试供电设备");
                request.setType("SENSOR");
                request.setZoneName("测试区域");
                request.setLocation("测试位置");
                request.setInstallPoint("测试安装点");
                request.setNetworkType("WIFI");
                request.setPowerType(powerType);

                mockMvc.perform(post("/api/devices")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.success").value(true))
                        .andExpect(jsonPath("$.data.powerType").value(powerType));
            }
        }
    }
}