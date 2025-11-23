package com.strawberry.irrigation.module_device.controller;

import com.strawberry.irrigation.common.constants.SystemConstants;
import com.strawberry.irrigation.common.response.Result;
import com.strawberry.irrigation.module_auth.utils.SecurityUtils;
import com.strawberry.irrigation.module_device.dto.*;
import com.strawberry.irrigation.module_device.service.DeviceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;

/**
 * 设备控制器
 * 通俗解释：提供设备的增删改查、心跳处理等核心设备管理接口。
 * 专业解释：REST Controller，封装设备领域的HTTP端点，依赖DeviceService完成业务逻辑。
 * 职责范围：设备生命周期管理、状态维护、心跳处理
 * 端点前缀：`/api/devices`
 * 权限约束：所有接口需认证；删除/更新等敏感操作建议管理员或资源所有者权限。
 * 注意：设备命令创建功能已迁移至灌溉控制模块(/api/irrigation)，此处仅保留查询接口
 */
@Slf4j
@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
@Validated
public class DeviceController {

    private final DeviceService deviceService;

    /**
     * 创建设备
     * 方法：POST `/api/devices`
     * 参数：`DeviceCreateRequest`（设备UID、名称、类型、分区、安装点等）
     * 返回：`Result<DeviceResponse>`（新建设备信息）
     */
    @PostMapping
    public ResponseEntity<Result<DeviceResponse>> createDevice(@Valid @RequestBody DeviceCreateRequest request) {
        log.info("接收到创建设备请求，UID: {}", request.getDeviceUid());
        DeviceResponse resp = deviceService.createDevice(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Result.success(SystemConstants.SUCCESS_CODE, SystemConstants.SUCCESS_MESSAGE, resp));
    }

    /**
     * 根据ID获取设备
     * 方法：GET `/api/devices/{id}`
     * 参数：路径变量 `id`
     * 返回：`Result<DeviceResponse>`（设备详情）
     */
    @GetMapping("/{id}")
    public ResponseEntity<Result<DeviceResponse>> getDeviceById(@PathVariable Long id) {
        log.info("接收到查询设备请求，ID: {}", id);
        DeviceResponse resp = deviceService.getDeviceById(id);
        return ResponseEntity.ok(Result.success(resp));
    }

    /**
     * 根据设备UID获取设备
     * 方法：GET `/api/devices/uid/{deviceUid}`
     * 参数：路径变量 `deviceUid`
     * 返回：`Result<DeviceResponse>`（设备详情）
     */
    @GetMapping("/uid/{deviceUid}")
    public ResponseEntity<Result<DeviceResponse>> getDeviceByUid(@PathVariable String deviceUid) {
        log.info("接收到根据UID查询设备请求，UID: {}", deviceUid);
        DeviceResponse resp = deviceService.getDeviceByUid(deviceUid);
        return ResponseEntity.ok(Result.success(resp));
    }

    /**
     * 获取所有设备列表
     * 方法：GET `/api/devices`
     * 参数：无
     * 返回：`Result<List<DeviceResponse>>`
     */
    @GetMapping
    public ResponseEntity<Result<List<DeviceResponse>>> getAllDevices() {
        log.info("接收到查询所有设备请求");
        List<DeviceResponse> list = deviceService.getAllDevices();
        return ResponseEntity.ok(Result.success(list));
    }

    /**
     * 分页获取设备列表
     * 方法：GET `/api/devices/page`
     * 参数：`page`（页码，>=1），`size`（每页大小，>=1）
     * 返回：`Result<List<DeviceResponse>>`
     */
    @GetMapping("/page")
    public ResponseEntity<Result<List<DeviceResponse>>> getDevicePage(
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页大小必须大于0") int size) {
        log.info("接收到分页查询设备请求，页码: {}, 每页大小: {}", page, size);
        List<DeviceResponse> list = deviceService.getDevicePage(page, size);
        return ResponseEntity.ok(Result.success(list));
    }

    /**
     * 更新设备信息
     * 方法：PUT `/api/devices/{id}`
     * 参数：路径变量 `id`；请求体 `DeviceUpdateRequest`
     * 返回：`Result<DeviceResponse>`（更新后设备信息）
     */
    @PutMapping("/{id}")
    public ResponseEntity<Result<DeviceResponse>> updateDevice(
            @PathVariable Long id,
            @Valid @RequestBody DeviceUpdateRequest request) {
        log.info("接收到更新设备请求，ID: {}", id);
        DeviceResponse resp = deviceService.updateDevice(id, request);
        return ResponseEntity.ok(Result.success(SystemConstants.SUCCESS_CODE,
                SystemConstants.SUCCESS_MESSAGE, resp));
    }

    /**
     * 删除设备
     * 方法：DELETE `/api/devices/{id}`
     * 参数：路径变量 `id`
     * 返回：`Result<Boolean>`
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Result<Boolean>> deleteDevice(@PathVariable Long id) {
        log.info("接收到删除设备请求，ID: {}", id);
        deviceService.deleteDevice(id);
        return ResponseEntity.ok(Result.success(true));
    }

    /**
     * 记录设备心跳
     * 方法：POST `/api/devices/heartbeats`
     */
    @PostMapping("/heartbeats")
    public ResponseEntity<Result<DeviceResponse>> recordHeartbeat(@Valid @RequestBody HeartbeatRequest request) {
        log.info("接收到设备心跳上报，UID: {}", request.getDeviceUid());
        DeviceResponse resp = deviceService.recordHeartbeat(request);
        return ResponseEntity.ok(Result.success(resp));
    }

    /**
     * 按设备UID查询命令列表（只读查询）
     * 方法：GET `/api/devices/{deviceUid}/commands`
     * 参数：路径变量 `deviceUid`
     * 返回：`Result<List<DeviceCommandResponse>>`
     * 注意：此接口仅用于查询历史命令，命令创建功能已迁移至 /api/irrigation
     */
    @GetMapping("/{deviceUid}/commands")
    public ResponseEntity<Result<List<DeviceCommandResponse>>> getCommandsByDeviceUid(@PathVariable String deviceUid) {
        log.info("接收到查询设备命令请求，UID: {}", deviceUid);
        List<DeviceCommandResponse> list = deviceService.getCommandsByDeviceUid(deviceUid);
        return ResponseEntity.ok(Result.success(list));
    }
}