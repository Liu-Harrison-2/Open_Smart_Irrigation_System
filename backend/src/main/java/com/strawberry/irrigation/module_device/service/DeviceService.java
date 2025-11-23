package com.strawberry.irrigation.module_device.service;

import com.strawberry.irrigation.module_device.dto.*;
import java.util.List;

/**
 * 设备领域服务接口
 * 说明：统一定义设备的增删改查、心跳上报等核心设备管理业务契约。
 * 职责范围：设备生命周期管理、状态维护、心跳处理
 * 使用场景：Controller 层通过该接口调用具体业务；实现类应保证参数校验、状态校验与持久化一致性。
 * 注意：设备命令相关功能已迁移至灌溉控制模块，此处仅保留查询接口用于向后兼容
 */
public interface DeviceService {
    /**
     * 创建设备的方法接口
     * 参数：request 设备创建参数（UID、名称、类型、网络/供电等）
     * 返回：新建设备信息
     * 异常：当 UID 重复或字段不合法抛出业务异常
     */
    DeviceResponse createDevice(DeviceCreateRequest request);

    /**
     * 根据主键ID获取设备详情
     * 参数：id 设备主键
     * 返回：设备信息
     * 异常：当设备不存在抛出业务异常
     */
    DeviceResponse getDeviceById(Long id);

    /**
     * 根据设备UID获取设备详情
     * 参数：deviceUid 设备唯一标识
     * 返回：设备信息
     * 异常：当设备不存在抛出业务异常
     */
    DeviceResponse getDeviceByUid(String deviceUid);

    /**
     * 获取所有设备列表
     * 返回：设备列表
     */
    List<DeviceResponse> getAllDevices();

    /**
     * 分页获取设备列表
     * 参数：page 页码（>=1），size 每页数量（1-100）
     * 返回：设备列表
     * 异常：参数不合法抛出业务异常
     */
    List<DeviceResponse> getDevicePage(int page, int size);

    /**
     * 更新设备信息
     * 参数：id 设备主键；request 更新参数（可选字段）
     * 返回：更新后的设备信息
     * 异常：当设备不存在或字段不合法抛出业务异常
     */
    DeviceResponse updateDevice(Long id, DeviceUpdateRequest request);

    /**
     * 删除设备
     * 参数：id 设备主键
     * 返回：无
     * 异常：当设备不存在抛出业务异常
     */
    void deleteDevice(Long id);

    /**
     * 记录设备心跳上报
     * 参数：request 心跳上报参数（状态、RSSI、电压、载荷）
     * 返回：更新后的设备信息
     * 异常：当设备不存在或状态非法抛出业务异常
     */
    DeviceResponse recordHeartbeat(HeartbeatRequest request);

    /**
     * 按设备UID查询命令列表（只读查询）
     * 参数：deviceUid 设备唯一标识
     * 返回：命令列表
     * 异常：当设备不存在抛出业务异常
     * 注意：此方法仅用于查询，命令创建功能已迁移至灌溉控制模块
     */
    List<DeviceCommandResponse> getCommandsByDeviceUid(String deviceUid);
}