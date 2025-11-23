package com.strawberry.irrigation.module_device.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * DeviceCreateRequest DTO 单元测试
 * 测试设备创建请求DTO的验证规则和数据绑定
 */
@DisplayName("设备创建请求DTO测试")
class DeviceCreateRequestTest {

    private Validator validator;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    @DisplayName("测试有效的设备创建请求")
    void testValidDeviceCreateRequest() {
        DeviceCreateRequest request = new DeviceCreateRequest();
        request.setDeviceUid("TEST_DEVICE_001");
        request.setName("测试设备");
        request.setType("GATEWAY");
        request.setZoneName("测试区域");
        request.setLocation("测试位置");
        request.setInstallPoint("测试安装点");
        request.setFirmwareVersion("1.0.0");
        request.setNetworkType("WIFI");
        request.setPowerType("AC");
        request.setRemark("测试备注");

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("测试设备UID为空的情况")
    void testEmptyDeviceUid() {
        DeviceCreateRequest request = createValidRequest();
        request.setDeviceUid("");

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        // 说明：deviceUid 同时受 @NotBlank 和 @Size(min=4,max=64) 约束，空字符串会触发两个验证错误
        // 因此不再强制断言 violations.size()==1，而是验证包含预期的“不能为空”错误信息
        Set<String> messages = violations.stream()
                .map(ConstraintViolation::getMessage)
                .collect(java.util.stream.Collectors.toSet());
        assertTrue(messages.contains("设备UID不能为空"));
        assertTrue(violations.stream().anyMatch(v -> "deviceUid".equals(v.getPropertyPath().toString())));
    }

    @Test
    @DisplayName("测试设备UID为null的情况")
    void testNullDeviceUid() {
        DeviceCreateRequest request = createValidRequest();
        request.setDeviceUid(null);

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        
        ConstraintViolation<DeviceCreateRequest> violation = violations.iterator().next();
        assertEquals("设备UID不能为空", violation.getMessage());
    }

    @Test
    @DisplayName("测试设备UID长度过短的情况")
    void testDeviceUidTooShort() {
        DeviceCreateRequest request = createValidRequest();
        request.setDeviceUid("ABC"); // 只有3个字符，小于最小长度4

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        
        ConstraintViolation<DeviceCreateRequest> violation = violations.iterator().next();
        assertEquals("设备UID长度需在4-64之间", violation.getMessage());
    }

    @Test
    @DisplayName("测试设备UID长度过长的情况")
    void testDeviceUidTooLong() {
        DeviceCreateRequest request = createValidRequest();
        // 创建一个65字符的字符串，超过最大长度64
        request.setDeviceUid("A".repeat(65));

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        
        ConstraintViolation<DeviceCreateRequest> violation = violations.iterator().next();
        assertEquals("设备UID长度需在4-64之间", violation.getMessage());
    }

    @Test
    @DisplayName("测试设备UID边界长度")
    void testDeviceUidBoundaryLength() {
        DeviceCreateRequest request = createValidRequest();
        
        // 测试最小长度4
        request.setDeviceUid("ABCD");
        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());
        
        // 测试最大长度64
        request.setDeviceUid("A".repeat(64));
        violations = validator.validate(request);
        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("测试设备名称为空的情况")
    void testEmptyDeviceName() {
        DeviceCreateRequest request = createValidRequest();
        request.setName("");

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        
        ConstraintViolation<DeviceCreateRequest> violation = violations.iterator().next();
        assertEquals("设备名称不能为空", violation.getMessage());
        assertEquals("name", violation.getPropertyPath().toString());
    }

    @Test
    @DisplayName("测试设备名称为null的情况")
    void testNullDeviceName() {
        DeviceCreateRequest request = createValidRequest();
        request.setName(null);

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        
        ConstraintViolation<DeviceCreateRequest> violation = violations.iterator().next();
        assertEquals("设备名称不能为空", violation.getMessage());
    }

    @Test
    @DisplayName("测试设备名称长度过长的情况")
    void testDeviceNameTooLong() {
        DeviceCreateRequest request = createValidRequest();
        // 创建一个101字符的字符串，超过最大长度100
        request.setName("测".repeat(101));

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        
        ConstraintViolation<DeviceCreateRequest> violation = violations.iterator().next();
        assertEquals("设备名称不能超过100字符", violation.getMessage());
    }

    @Test
    @DisplayName("测试设备名称最大长度边界")
    void testDeviceNameMaxLength() {
        DeviceCreateRequest request = createValidRequest();
        request.setName("测".repeat(100)); // 正好100个字符

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty());
    }

    @Test
    @DisplayName("测试设备类型为空的情况")
    void testEmptyDeviceType() {
        DeviceCreateRequest request = createValidRequest();
        request.setType("");

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        
        ConstraintViolation<DeviceCreateRequest> violation = violations.iterator().next();
        assertEquals("设备类型不能为空", violation.getMessage());
        assertEquals("type", violation.getPropertyPath().toString());
    }

    @Test
    @DisplayName("测试设备类型为null的情况")
    void testNullDeviceType() {
        DeviceCreateRequest request = createValidRequest();
        request.setType(null);

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertEquals(1, violations.size());
        
        ConstraintViolation<DeviceCreateRequest> violation = violations.iterator().next();
        assertEquals("设备类型不能为空", violation.getMessage());
    }

    @Test
    @DisplayName("测试多个字段同时为空的情况")
    void testMultipleEmptyFields() {
        DeviceCreateRequest request = new DeviceCreateRequest();
        request.setDeviceUid("");
        request.setName("");
        request.setType("");

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        // 不限定具体数量，验证至少包含三个必填字段的“不能为空”错误信息
        Set<String> messages = violations.stream()
                .map(ConstraintViolation::getMessage)
                .collect(java.util.stream.Collectors.toSet());

        assertTrue(messages.contains("设备UID不能为空"));
        assertTrue(messages.contains("设备名称不能为空"));
        assertTrue(messages.contains("设备类型不能为空"));
    }

    @Test
    @DisplayName("测试可选字段为null的情况")
    void testOptionalFieldsNull() {
        DeviceCreateRequest request = new DeviceCreateRequest();
        request.setDeviceUid("TEST_DEVICE_001");
        request.setName("测试设备");
        request.setType("GATEWAY");
        // 所有可选字段设为null
        request.setZoneName(null);
        request.setLocation(null);
        request.setInstallPoint(null);
        request.setFirmwareVersion(null);
        request.setNetworkType(null);
        request.setPowerType(null);
        request.setRemark(null);

        Set<ConstraintViolation<DeviceCreateRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty()); // 可选字段为null应该不会产生验证错误
    }

    @Test
    @DisplayName("测试Getter和Setter方法")
    void testGettersAndSetters() {
        DeviceCreateRequest request = new DeviceCreateRequest();
        
        request.setDeviceUid("TEST_UID");
        assertEquals("TEST_UID", request.getDeviceUid());
        
        request.setName("测试名称");
        assertEquals("测试名称", request.getName());
        
        request.setType("GATEWAY");
        assertEquals("GATEWAY", request.getType());
        
        request.setZoneName("测试区域");
        assertEquals("测试区域", request.getZoneName());
        
        request.setLocation("测试位置");
        assertEquals("测试位置", request.getLocation());
        
        request.setInstallPoint("测试安装点");
        assertEquals("测试安装点", request.getInstallPoint());
        
        request.setFirmwareVersion("1.0.0");
        assertEquals("1.0.0", request.getFirmwareVersion());
        
        request.setNetworkType("WIFI");
        assertEquals("WIFI", request.getNetworkType());
        
        request.setPowerType("AC");
        assertEquals("AC", request.getPowerType());
        
        request.setRemark("测试备注");
        assertEquals("测试备注", request.getRemark());
    }

    /**
     * 创建一个有效的设备创建请求对象
     */
    private DeviceCreateRequest createValidRequest() {
        DeviceCreateRequest request = new DeviceCreateRequest();
        request.setDeviceUid("TEST_DEVICE_001");
        request.setName("测试设备");
        request.setType("GATEWAY");
        return request;
    }
}