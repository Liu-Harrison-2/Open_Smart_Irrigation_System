package com.strawberry.irrigation.module_device.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.irrigation.module_device.dto.*;
import com.strawberry.irrigation.module_device.service.DeviceService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import org.junit.jupiter.api.Assertions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 设备管理模块高级集成测试
 * 补充现有集成测试的覆盖范围，专注于复杂场景和边界情况
 * 
 * 测试覆盖范围：
 * 1. 并发操作测试
 * 2. 批量操作测试
 * 3. 性能边界测试
 * 4. 数据一致性测试
 * 5. 复杂业务场景测试
 * 6. 错误恢复测试
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("设备管理模块高级集成测试")
class DeviceManagementAdvancedIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DeviceService deviceService;

    @Nested
    @DisplayName("并发操作测试")
    class ConcurrentOperationTests {

        @Test
        @DisplayName("并发创建设备 - 确保数据一致性")
        void concurrentDeviceCreation_数据一致性_成功处理() throws Exception {
            int threadCount = 10;
            CountDownLatch latch = new CountDownLatch(threadCount);
            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            
            for (int i = 0; i < threadCount; i++) {
                final int index = i;
                executor.submit(() -> {
                    try {
                        DeviceCreateRequest request = new DeviceCreateRequest();
                        request.setDeviceUid("CONCURRENT_DEVICE_" + String.format("%03d", index));
                        request.setName("并发测试设备" + index);
                        request.setType("SENSOR");
                        request.setZoneName("并发测试区域");
                        request.setLocation("并发测试位置" + index);
                        
                        mockMvc.perform(post("/api/devices")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true));
                        
                    } catch (Exception e) {
                        fail("并发创建设备失败: " + e.getMessage());
                    } finally {
                        latch.countDown();
                    }
                });
            }
            
            Assertions.assertTrue(latch.await(30, TimeUnit.SECONDS), "并发操作超时");
            executor.shutdown();
            
            // 验证所有设备都已创建
            mockMvc.perform(get("/api/devices"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(threadCount)));
        }

        @Test
        @DisplayName("并发心跳处理 - 状态更新一致性")
        void concurrentHeartbeatProcessing_状态一致性_成功处理() throws Exception {
            // 先创建一个设备
            DeviceCreateRequest createRequest = new DeviceCreateRequest();
            createRequest.setDeviceUid("HEARTBEAT_TEST_DEVICE");
            createRequest.setName("心跳测试设备");
            createRequest.setType("GATEWAY");
            
            String createResponse = mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            
            // 并发发送心跳
            int heartbeatCount = 20;
            CountDownLatch latch = new CountDownLatch(heartbeatCount);
            ExecutorService executor = Executors.newFixedThreadPool(5);
            
            for (int i = 0; i < heartbeatCount; i++) {
                final int index = i;
                executor.submit(() -> {
                    try {
                        HeartbeatRequest heartbeatRequest = new HeartbeatRequest();
                        heartbeatRequest.setDeviceUid("HEARTBEAT_TEST_DEVICE");
                        heartbeatRequest.setStatus("ONLINE");
                        heartbeatRequest.setRssi(-45 - index);
                        heartbeatRequest.setVoltage(12.0 + (index * 0.1));
                        heartbeatRequest.setPayload("{\"sequence\": " + index + "}");
                        
                        mockMvc.perform(post("/api/devices/heartbeats")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(heartbeatRequest)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true));
                        
                    } catch (Exception e) {
                        fail("并发心跳处理失败: " + e.getMessage());
                    } finally {
                        latch.countDown();
                    }
                });
            }
            
            Assertions.assertTrue(latch.await(30, TimeUnit.SECONDS), "并发心跳处理超时");
            executor.shutdown();
            
            // 验证设备状态为在线
            mockMvc.perform(get("/api/devices/uid/HEARTBEAT_TEST_DEVICE"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.status").value("ONLINE"));
        }
    }

    @Nested
    @DisplayName("批量操作测试")
    class BatchOperationTests {

        @Test
        @DisplayName("批量创建不同类型设备 - 验证类型多样性")
        void batchCreateDifferentDeviceTypes_类型多样性_成功创建() throws Exception {
            String[] deviceTypes = {"GATEWAY", "CONTROLLER", "VALVE", "PUMP", "SENSOR"};
            String[] networkTypes = {"LTE", "WIFI", "ETH", "NONE"};
            String[] powerTypes = {"AC", "DC", "SOLAR", "BATTERY"};
            
            for (int i = 0; i < deviceTypes.length; i++) {
                DeviceCreateRequest request = new DeviceCreateRequest();
                request.setDeviceUid("BATCH_DEVICE_" + String.format("%03d", i));
                request.setName("批量测试设备" + i + " - " + deviceTypes[i]);
                request.setType(deviceTypes[i]);
                request.setZoneName("批量测试区域" + (i % 3));
                request.setLocation("批量测试位置" + i);
                request.setNetworkType(networkTypes[i % networkTypes.length]);
                request.setPowerType(powerTypes[i % powerTypes.length]);
                request.setRemark("批量创建的" + deviceTypes[i] + "设备");
                
                mockMvc.perform(post("/api/devices")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.success").value(true))
                        .andExpect(jsonPath("$.data.type").value(deviceTypes[i]))
                        .andExpect(jsonPath("$.data.networkType").value(networkTypes[i % networkTypes.length]))
                        .andExpect(jsonPath("$.data.powerType").value(powerTypes[i % powerTypes.length]));
            }
            
            // 验证所有设备都已创建
            mockMvc.perform(get("/api/devices"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(deviceTypes.length)));
        }

        @Test
        @DisplayName("批量心跳处理 - 不同状态设备")
        void batchHeartbeatProcessing_不同状态_成功处理() throws Exception {
            // 创建多个设备
            String[] deviceUids = {"BATCH_HB_001", "BATCH_HB_002", "BATCH_HB_003"};
            String[] statuses = {"ONLINE", "OFFLINE", "FAULT"};
            
            for (int i = 0; i < deviceUids.length; i++) {
                DeviceCreateRequest createRequest = new DeviceCreateRequest();
                createRequest.setDeviceUid(deviceUids[i]);
                createRequest.setName("批量心跳测试设备" + i);
                createRequest.setType("SENSOR");
                
                mockMvc.perform(post("/api/devices")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(createRequest)))
                        .andExpect(status().isOk());
            }
            
            // 批量发送不同状态的心跳
            for (int i = 0; i < deviceUids.length; i++) {
                HeartbeatRequest heartbeatRequest = new HeartbeatRequest();
                heartbeatRequest.setDeviceUid(deviceUids[i]);
                heartbeatRequest.setStatus(statuses[i]);
                heartbeatRequest.setRssi(-50 - (i * 10));
                heartbeatRequest.setVoltage(12.0 - (i * 0.5));
                heartbeatRequest.setPayload("{\"batch_index\": " + i + ", \"status\": \"" + statuses[i] + "\"}");
                
                mockMvc.perform(post("/api/devices/heartbeats")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(heartbeatRequest)))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.success").value(true));
                
                // 验证设备状态已更新
                mockMvc.perform(get("/api/devices/uid/" + deviceUids[i]))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.success").value(true))
                        .andExpect(jsonPath("$.data.status").value(statuses[i]));
            }
        }
    }

    @Nested
    @DisplayName("边界条件测试")
    class BoundaryConditionTests {

        @Test
        @DisplayName("设备UID边界长度测试")
        void deviceUidBoundaryLength_边界值_正确处理() throws Exception {
            // 测试最小长度（4字符）
            DeviceCreateRequest minRequest = new DeviceCreateRequest();
            minRequest.setDeviceUid("ABCD");
            minRequest.setName("最小UID设备");
            minRequest.setType("SENSOR");
            
            mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(minRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.deviceUid").value("ABCD"));
            
            // 测试最大长度（64字符）
            DeviceCreateRequest maxRequest = new DeviceCreateRequest();
            maxRequest.setDeviceUid("A".repeat(64));
            maxRequest.setName("最大UID设备");
            maxRequest.setType("SENSOR");
            
            mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(maxRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.deviceUid").value("A".repeat(64)));
        }

        @Test
        @DisplayName("设备名称边界长度测试")
        void deviceNameBoundaryLength_边界值_正确处理() throws Exception {
            // 测试最大长度（100字符）
            DeviceCreateRequest request = new DeviceCreateRequest();
            request.setDeviceUid("BOUNDARY_NAME_TEST");
            request.setName("测".repeat(100));
            request.setType("SENSOR");
            
            mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.name").value("测".repeat(100)));
        }

        @Test
        @DisplayName("分页查询边界测试")
        void paginationBoundary_边界值_正确处理() throws Exception {
            // 创建一些测试设备
            for (int i = 0; i < 5; i++) {
                DeviceCreateRequest request = new DeviceCreateRequest();
                request.setDeviceUid("PAGE_TEST_" + String.format("%03d", i));
                request.setName("分页测试设备" + i);
                request.setType("SENSOR");
                
                mockMvc.perform(post("/api/devices")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                        .andExpect(status().isOk());
            }
            
            // 测试第一页（注意：当前分页接口返回列表，非Page对象）
            mockMvc.perform(get("/api/devices/page")
                            .param("page", "1")
                            .param("size", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.length()").value(lessThanOrEqualTo(2)));
        }
    }

    @Nested
    @DisplayName("数据一致性测试")
    class DataConsistencyTests {

        @Test
        @DisplayName("设备更新后数据一致性验证")
        void deviceUpdateConsistency_更新后验证_数据一致() throws Exception {
            // 创建设备
            DeviceCreateRequest createRequest = new DeviceCreateRequest();
            createRequest.setDeviceUid("CONSISTENCY_TEST_DEVICE");
            createRequest.setName("一致性测试设备");
            createRequest.setType("VALVE");
            createRequest.setZoneName("原始区域");
            createRequest.setLocation("原始位置");
            createRequest.setRemark("原始备注");
            
            String createResponse = mockMvc.perform(post("/api/devices")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(createRequest)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            
            // 提取设备ID
            Long deviceId = objectMapper.readTree(createResponse)
                    .path("data").path("id").asLong();
            
            // 更新设备
            DeviceUpdateRequest updateRequest = new DeviceUpdateRequest();
            updateRequest.setName("更新后的一致性测试设备");
            updateRequest.setStatus("ONLINE");
            updateRequest.setZoneName("更新后区域");
            updateRequest.setLocation("更新后位置");
            updateRequest.setRemark("更新后备注");
            
            mockMvc.perform(put("/api/devices/" + deviceId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(updateRequest)))
                    .andExpect(status().isOk());
            
            // 验证更新后的字段
            mockMvc.perform(get("/api/devices/" + deviceId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.name").value("更新后的一致性测试设备"))
                    .andExpect(jsonPath("$.data.status").value("ONLINE"))
                    .andExpect(jsonPath("$.data.zoneName").value("更新后区域"))
                    .andExpect(jsonPath("$.data.location").value("更新后位置"))
                    .andExpect(jsonPath("$.data.remark").value("更新后备注"));
        }
    }
}