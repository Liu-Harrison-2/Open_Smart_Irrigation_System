package com.strawberry.irrigation.module_device.enums;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DeviceStatus 枚举类单元测试
 * 测试设备状态枚举的各种功能和边界情况
 */
@DisplayName("设备状态枚举测试")
class DeviceStatusTest {

    @Test
    @DisplayName("测试所有枚举值的描述")
    void testEnumDescriptions() {
        assertEquals("在线", DeviceStatus.ONLINE.getDescription());
        assertEquals("离线", DeviceStatus.OFFLINE.getDescription());
        assertEquals("未激活", DeviceStatus.INACTIVE.getDescription());
        assertEquals("故障", DeviceStatus.FAULT.getDescription());
    }

    @Test
    @DisplayName("测试枚举值数量")
    void testEnumCount() {
        DeviceStatus[] values = DeviceStatus.values();
        assertEquals(4, values.length);
    }

    @ParameterizedTest
    @DisplayName("测试有效字符串转换为枚举")
    @ValueSource(strings = {"ONLINE", "OFFLINE", "INACTIVE", "FAULT"})
    void testValidFromString(String value) {
        DeviceStatus result = DeviceStatus.fromString(value);
        assertNotNull(result);
        assertEquals(value, result.name());
    }

    @ParameterizedTest
    @DisplayName("测试小写字符串转换为枚举")
    @ValueSource(strings = {"online", "offline", "inactive", "fault"})
    void testLowerCaseFromString(String value) {
        DeviceStatus result = DeviceStatus.fromString(value);
        assertNotNull(result);
        assertEquals(value.toUpperCase(), result.name());
    }

    @ParameterizedTest
    @DisplayName("测试混合大小写字符串转换为枚举")
    @ValueSource(strings = {"Online", "Offline", "Inactive", "Fault"})
    void testMixedCaseFromString(String value) {
        DeviceStatus result = DeviceStatus.fromString(value);
        assertNotNull(result);
        assertEquals(value.toUpperCase(), result.name());
    }

    @ParameterizedTest
    @DisplayName("测试无效字符串转换为枚举")
    @ValueSource(strings = {"INVALID", "UNKNOWN", "TEST", "", " "})
    void testInvalidFromString(String value) {
        DeviceStatus result = DeviceStatus.fromString(value);
        assertNull(result);
    }

    @ParameterizedTest
    @DisplayName("测试null和空字符串转换为枚举")
    @NullAndEmptySource
    void testNullAndEmptyFromString(String value) {
        DeviceStatus result = DeviceStatus.fromString(value);
        assertNull(result);
    }

    @ParameterizedTest
    @DisplayName("测试有效字符串验证")
    @ValueSource(strings = {"ONLINE", "OFFLINE", "INACTIVE", "FAULT", "online", "offline"})
    void testValidIsValid(String value) {
        assertTrue(DeviceStatus.isValid(value));
    }

    @ParameterizedTest
    @DisplayName("测试无效字符串验证")
    @ValueSource(strings = {"INVALID", "UNKNOWN", "TEST", "", " "})
    void testInvalidIsValid(String value) {
        assertFalse(DeviceStatus.isValid(value));
    }

    @ParameterizedTest
    @DisplayName("测试null和空字符串验证")
    @NullAndEmptySource
    void testNullAndEmptyIsValid(String value) {
        assertFalse(DeviceStatus.isValid(value));
    }

    @Test
    @DisplayName("测试枚举值的一致性")
    void testEnumConsistency() {
        for (DeviceStatus status : DeviceStatus.values()) {
            // 测试 fromString 和 isValid 的一致性
            assertTrue(DeviceStatus.isValid(status.name()));
            assertEquals(status, DeviceStatus.fromString(status.name()));
            
            // 测试描述不为空
            assertNotNull(status.getDescription());
            assertFalse(status.getDescription().trim().isEmpty());
        }
    }

    @Test
    @DisplayName("测试枚举的toString方法")
    void testToString() {
        assertEquals("ONLINE", DeviceStatus.ONLINE.toString());
        assertEquals("OFFLINE", DeviceStatus.OFFLINE.toString());
        assertEquals("INACTIVE", DeviceStatus.INACTIVE.toString());
        assertEquals("FAULT", DeviceStatus.FAULT.toString());
    }

    @Test
    @DisplayName("测试设备状态的业务逻辑")
    void testDeviceStatusBusinessLogic() {
        // 测试在线状态
        assertTrue(DeviceStatus.isValid("ONLINE"));
        assertEquals("在线", DeviceStatus.ONLINE.getDescription());
        
        // 测试离线状态
        assertTrue(DeviceStatus.isValid("OFFLINE"));
        assertEquals("离线", DeviceStatus.OFFLINE.getDescription());
        
        // 测试未激活状态
        assertTrue(DeviceStatus.isValid("INACTIVE"));
        assertEquals("未激活", DeviceStatus.INACTIVE.getDescription());
        
        // 测试故障状态
        assertTrue(DeviceStatus.isValid("FAULT"));
        assertEquals("故障", DeviceStatus.FAULT.getDescription());
    }
}