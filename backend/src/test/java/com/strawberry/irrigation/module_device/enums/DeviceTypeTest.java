package com.strawberry.irrigation.module_device.enums;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DeviceType 枚举类单元测试
 * 测试设备类型枚举的各种功能和边界情况
 */
@DisplayName("设备类型枚举测试")
class DeviceTypeTest {

    @Test
    @DisplayName("测试所有枚举值的描述")
    void testEnumDescriptions() {
        assertEquals("网关设备", DeviceType.GATEWAY.getDescription());
        assertEquals("控制器设备", DeviceType.CONTROLLER.getDescription());
        assertEquals("阀门设备", DeviceType.VALVE.getDescription());
        assertEquals("水泵设备", DeviceType.PUMP.getDescription());
        assertEquals("传感器设备", DeviceType.SENSOR.getDescription());
    }

    @Test
    @DisplayName("测试枚举值数量")
    void testEnumCount() {
        DeviceType[] values = DeviceType.values();
        assertEquals(5, values.length);
    }

    @ParameterizedTest
    @DisplayName("测试有效字符串转换为枚举")
    @ValueSource(strings = {"GATEWAY", "CONTROLLER", "VALVE", "PUMP", "SENSOR"})
    void testValidFromString(String value) {
        DeviceType result = DeviceType.fromString(value);
        assertNotNull(result);
        assertEquals(value, result.name());
    }

    @ParameterizedTest
    @DisplayName("测试小写字符串转换为枚举")
    @ValueSource(strings = {"gateway", "controller", "valve", "pump", "sensor"})
    void testLowerCaseFromString(String value) {
        DeviceType result = DeviceType.fromString(value);
        assertNotNull(result);
        assertEquals(value.toUpperCase(), result.name());
    }

    @ParameterizedTest
    @DisplayName("测试混合大小写字符串转换为枚举")
    @ValueSource(strings = {"Gateway", "Controller", "Valve", "Pump", "Sensor"})
    void testMixedCaseFromString(String value) {
        DeviceType result = DeviceType.fromString(value);
        assertNotNull(result);
        assertEquals(value.toUpperCase(), result.name());
    }

    @ParameterizedTest
    @DisplayName("测试无效字符串转换为枚举")
    @ValueSource(strings = {"INVALID", "UNKNOWN", "TEST", "", " "})
    void testInvalidFromString(String value) {
        DeviceType result = DeviceType.fromString(value);
        assertNull(result);
    }

    @ParameterizedTest
    @DisplayName("测试null和空字符串转换为枚举")
    @NullAndEmptySource
    void testNullAndEmptyFromString(String value) {
        DeviceType result = DeviceType.fromString(value);
        assertNull(result);
    }

    @ParameterizedTest
    @DisplayName("测试有效字符串验证")
    @ValueSource(strings = {"GATEWAY", "CONTROLLER", "VALVE", "PUMP", "SENSOR", "gateway", "controller"})
    void testValidIsValid(String value) {
        assertTrue(DeviceType.isValid(value));
    }

    @ParameterizedTest
    @DisplayName("测试无效字符串验证")
    @ValueSource(strings = {"INVALID", "UNKNOWN", "TEST", "", " "})
    void testInvalidIsValid(String value) {
        assertFalse(DeviceType.isValid(value));
    }

    @ParameterizedTest
    @DisplayName("测试null和空字符串验证")
    @NullAndEmptySource
    void testNullAndEmptyIsValid(String value) {
        assertFalse(DeviceType.isValid(value));
    }

    @Test
    @DisplayName("测试枚举值的一致性")
    void testEnumConsistency() {
        for (DeviceType type : DeviceType.values()) {
            // 测试 fromString 和 isValid 的一致性
            assertTrue(DeviceType.isValid(type.name()));
            assertEquals(type, DeviceType.fromString(type.name()));
            
            // 测试描述不为空
            assertNotNull(type.getDescription());
            assertFalse(type.getDescription().trim().isEmpty());
        }
    }

    @Test
    @DisplayName("测试枚举的toString方法")
    void testToString() {
        assertEquals("GATEWAY", DeviceType.GATEWAY.toString());
        assertEquals("CONTROLLER", DeviceType.CONTROLLER.toString());
        assertEquals("VALVE", DeviceType.VALVE.toString());
        assertEquals("PUMP", DeviceType.PUMP.toString());
        assertEquals("SENSOR", DeviceType.SENSOR.toString());
    }
}