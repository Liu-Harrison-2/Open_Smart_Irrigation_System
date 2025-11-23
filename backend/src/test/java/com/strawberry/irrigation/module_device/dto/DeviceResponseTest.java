package com.strawberry.irrigation.module_device.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;

import com.strawberry.irrigation.module_device.entity.Device;

/**
 * DeviceResponse DTO 单元测试
 * 测试设备响应DTO的数据绑定和基本功能
 */
@DisplayName("设备响应DTO测试")
class DeviceResponseTest {

    @Test
    @DisplayName("测试DeviceResponse的Getter和Setter方法")
    void testGettersAndSetters() {
        DeviceResponse response = new DeviceResponse(new Device());
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime createdAt = now.minusDays(1);
        OffsetDateTime updatedAt = now.minusHours(1);
        
        // 设置所有字段
        response.setId(1L);
        response.setDeviceUid("TEST_DEVICE_001");
        response.setName("测试设备");
        response.setType("GATEWAY");
        response.setStatus("ONLINE");
        response.setZoneName("测试区域");
        response.setLocation("测试位置");
        response.setInstallPoint("测试安装点");
        response.setFirmwareVersion("1.0.0");
        response.setNetworkType("WIFI");
        response.setPowerType("AC");
        response.setLastHeartbeat(now);
        response.setCreatedAt(createdAt);
        response.setUpdatedAt(updatedAt);
        response.setRemark("测试备注");
        
        // 验证所有字段
        assertEquals(1L, response.getId());
        assertEquals("TEST_DEVICE_001", response.getDeviceUid());
        assertEquals("测试设备", response.getName());
        assertEquals("GATEWAY", response.getType());
        assertEquals("ONLINE", response.getStatus());
        assertEquals("测试区域", response.getZoneName());
        assertEquals("测试位置", response.getLocation());
        assertEquals("测试安装点", response.getInstallPoint());
        assertEquals("1.0.0", response.getFirmwareVersion());
        assertEquals("WIFI", response.getNetworkType());
        assertEquals("AC", response.getPowerType());
        assertEquals(now, response.getLastHeartbeat());
        assertEquals(createdAt, response.getCreatedAt());
        assertEquals(updatedAt, response.getUpdatedAt());
        assertEquals("测试备注", response.getRemark());
    }

    @Test
    @DisplayName("测试DeviceResponse的默认构造函数")
    void testDefaultConstructor() {
        DeviceResponse response = new DeviceResponse(new Device());
        
        assertNull(response.getId());
        assertNull(response.getDeviceUid());
        assertNull(response.getName());
        assertNull(response.getType());
        assertNull(response.getStatus());
        assertNull(response.getZoneName());
        assertNull(response.getLocation());
        assertNull(response.getInstallPoint());
        assertNull(response.getFirmwareVersion());
        assertNull(response.getNetworkType());
        assertNull(response.getPowerType());
        assertNull(response.getLastHeartbeat());
        assertNull(response.getCreatedAt());
        assertNull(response.getUpdatedAt());
        assertNull(response.getRemark());
    }

    @Test
    @DisplayName("测试DeviceResponse的equals和hashCode方法")
    void testEqualsAndHashCode() {
        DeviceResponse response1 = createSampleResponse();
        DeviceResponse response2 = createSampleResponse();
        DeviceResponse response3 = createSampleResponse();
        response3.setId(2L); // 不同的ID
        
        // 测试equals方法
        assertEquals(response1, response2);
        assertNotEquals(response1, response3);
        assertNotEquals(response1, null);
        assertNotEquals(response1, "not a DeviceResponse");
        
        // 测试hashCode方法
        assertEquals(response1.hashCode(), response2.hashCode());
        // 注意：不同对象的hashCode可能相同，但相同对象的hashCode必须相同
    }

    @Test
    @DisplayName("测试DeviceResponse的toString方法")
    void testToString() {
        DeviceResponse response = createSampleResponse();
        String toString = response.toString();
        
        assertNotNull(toString);
        assertTrue(toString.contains("DeviceResponse"));
        assertTrue(toString.contains("TEST_DEVICE_001"));
        assertTrue(toString.contains("测试设备"));
        assertTrue(toString.contains("GATEWAY"));
        assertTrue(toString.contains("ONLINE"));
    }

    @Test
    @DisplayName("测试设置null值")
    void testNullValues() {
        DeviceResponse response = createSampleResponse();
        
        // 设置所有字段为null
        response.setId(null);
        response.setDeviceUid(null);
        response.setName(null);
        response.setType(null);
        response.setStatus(null);
        response.setZoneName(null);
        response.setLocation(null);
        response.setInstallPoint(null);
        response.setFirmwareVersion(null);
        response.setNetworkType(null);
        response.setPowerType(null);
        response.setLastHeartbeat(null);
        response.setCreatedAt(null);
        response.setUpdatedAt(null);
        response.setRemark(null);
        
        // 验证所有字段都为null
        assertNull(response.getId());
        assertNull(response.getDeviceUid());
        assertNull(response.getName());
        assertNull(response.getType());
        assertNull(response.getStatus());
        assertNull(response.getZoneName());
        assertNull(response.getLocation());
        assertNull(response.getInstallPoint());
        assertNull(response.getFirmwareVersion());
        assertNull(response.getNetworkType());
        assertNull(response.getPowerType());
        assertNull(response.getLastHeartbeat());
        assertNull(response.getCreatedAt());
        assertNull(response.getUpdatedAt());
        assertNull(response.getRemark());
    }

    @Test
    @DisplayName("测试时间字段的处理")
    void testTimeFields() {
        DeviceResponse response = new DeviceResponse(new Device());
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime past = now.minusDays(1);
        OffsetDateTime future = now.plusHours(1);
        
        response.setLastHeartbeat(now);
        response.setCreatedAt(past);
        response.setUpdatedAt(future);
        
        assertEquals(now, response.getLastHeartbeat());
        assertEquals(past, response.getCreatedAt());
        assertEquals(future, response.getUpdatedAt());
        
        // 验证时间关系
        assertTrue(response.getCreatedAt().isBefore(response.getLastHeartbeat()));
        assertTrue(response.getLastHeartbeat().isBefore(response.getUpdatedAt()));
    }

    @Test
    @DisplayName("测试设备类型和状态的有效值")
    void testValidDeviceTypeAndStatus() {
        DeviceResponse response = new DeviceResponse(new Device());
        
        // 测试有效的设备类型
        String[] validTypes = {"GATEWAY", "CONTROLLER", "VALVE", "PUMP", "SENSOR"};
        for (String type : validTypes) {
            response.setType(type);
            assertEquals(type, response.getType());
        }
        
        // 测试有效的设备状态
        String[] validStatuses = {"ONLINE", "OFFLINE", "INACTIVE", "FAULT"};
        for (String status : validStatuses) {
            response.setStatus(status);
            assertEquals(status, response.getStatus());
        }
    }

    @Test
    @DisplayName("测试网络类型和供电类型的有效值")
    void testValidNetworkAndPowerTypes() {
        DeviceResponse response = new DeviceResponse(new Device());
        
        // 测试有效的网络类型
        String[] validNetworkTypes = {"LTE", "WIFI", "ETH", "NONE"};
        for (String networkType : validNetworkTypes) {
            response.setNetworkType(networkType);
            assertEquals(networkType, response.getNetworkType());
        }
        
        // 测试有效的供电类型
        String[] validPowerTypes = {"AC", "DC", "SOLAR", "BATTERY"};
        for (String powerType : validPowerTypes) {
            response.setPowerType(powerType);
            assertEquals(powerType, response.getPowerType());
        }
    }

    @Test
    @DisplayName("测试字符串字段的边界情况")
    void testStringFieldBoundaries() {
        DeviceResponse response = new DeviceResponse(new Device());
        
        // 测试空字符串
        response.setDeviceUid("");
        response.setName("");
        response.setRemark("");
        
        assertEquals("", response.getDeviceUid());
        assertEquals("", response.getName());
        assertEquals("", response.getRemark());
        
        // 测试长字符串
        String longString = "A".repeat(1000);
        response.setRemark(longString);
        assertEquals(longString, response.getRemark());
    }

    /**
     * 创建一个示例DeviceResponse对象
     */
    private DeviceResponse createSampleResponse() {
        DeviceResponse response = new DeviceResponse(new Device());
        OffsetDateTime now = OffsetDateTime.now();
        
        response.setId(1L);
        response.setDeviceUid("TEST_DEVICE_001");
        response.setName("测试设备");
        response.setType("GATEWAY");
        response.setStatus("ONLINE");
        response.setZoneName("测试区域");
        response.setLocation("测试位置");
        response.setInstallPoint("测试安装点");
        response.setFirmwareVersion("1.0.0");
        response.setNetworkType("WIFI");
        response.setPowerType("AC");
        response.setLastHeartbeat(now);
        response.setCreatedAt(now.minusDays(1));
        response.setUpdatedAt(now.minusHours(1));
        response.setRemark("测试备注");
        
        return response;
    }
}