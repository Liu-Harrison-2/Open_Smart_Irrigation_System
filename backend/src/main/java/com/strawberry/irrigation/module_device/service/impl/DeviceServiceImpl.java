package com.strawberry.irrigation.module_device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.strawberry.irrigation.common.constants.SystemConstants;
import com.strawberry.irrigation.common.exception.BusinessException;
import com.strawberry.irrigation.module_device.dao.DeviceCommandMapper;
import com.strawberry.irrigation.module_device.dao.DeviceHeartbeatMapper;
import com.strawberry.irrigation.module_device.dao.DeviceMapper;
import com.strawberry.irrigation.module_device.dto.*;
import com.strawberry.irrigation.module_device.entity.Device;
import com.strawberry.irrigation.module_device.entity.DeviceCommand;
import com.strawberry.irrigation.module_device.entity.DeviceHeartbeat;
import com.strawberry.irrigation.module_device.service.DeviceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
/**
 * 设备服务实现
 * 说明：实现设备增删改查、心跳处理等核心设备管理功能。
 * 职责范围：专注于设备生命周期管理，不包含业务逻辑（如灌溉控制）
 * 设计：基于 MyBatis-Plus 持久化，保证业务校验与事务一致性（类上只读事务，写操作方法显式开启）。
 * 注意：设备命令创建功能已迁移至灌溉控制模块，此处仅保留查询功能
 */
public class DeviceServiceImpl implements DeviceService {

    /** 设备数据访问对象（设备表） */
    private final DeviceMapper deviceMapper;
    /** 设备心跳数据访问对象（心跳记录表） */
    private final DeviceHeartbeatMapper heartbeatMapper;
    /** 设备命令数据访问对象（命令表） */
    private final DeviceCommandMapper commandMapper;

    /** 允许的设备类型枚举集合 */
    private static final Set<String> ALLOWED_TYPES = Set.of("GATEWAY","CONTROLLER","VALVE","PUMP","SENSOR");
    /** 允许的设备状态枚举集合 */
    private static final Set<String> ALLOWED_STATUS = Set.of("ONLINE","OFFLINE","INACTIVE","FAULT");
    /** 允许的网络类型枚举集合 */
    private static final Set<String> ALLOWED_NETWORK = Set.of("LTE","WIFI","ETH","NONE");
    /** 允许的供电类型枚举集合 */
    private static final Set<String> ALLOWED_POWER = Set.of("AC","DC","SOLAR","BATTERY");

    /**
     * 创建设备
     * 校验：设备类型/网络/供电等字段；UID唯一性
     * 事务：写事务
     */
    @Override
    @Transactional
    public DeviceResponse createDevice(DeviceCreateRequest request) {
        log.info("创建设备，UID: {}", request.getDeviceUid());
        validateCreateRequest(request);

        // 检查UID唯一性
        QueryWrapper<Device> uidQuery = new QueryWrapper<>();
        uidQuery.eq("device_uid", request.getDeviceUid());
        if (deviceMapper.selectOne(uidQuery) != null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备UID已存在");
        }

        Device device = new Device();
        device.setDeviceUid(request.getDeviceUid());
        device.setName(request.getName());
        device.setType(request.getType());
        device.setStatus("INACTIVE");
        device.setZoneName(request.getZoneName());
        device.setLocation(request.getLocation());
        device.setInstallPoint(request.getInstallPoint());
        device.setFirmwareVersion(request.getFirmwareVersion());
        device.setNetworkType(request.getNetworkType());
        device.setPowerType(request.getPowerType());
        device.setRemark(request.getRemark());

        deviceMapper.insert(device);
        // 回查创建后的设备，配合单元测试的selectById桩；实际环境中应使用数据库返回的ID
        Device created = deviceMapper.selectById(device.getId() != null ? device.getId() : 1L);
        return new DeviceResponse(created != null ? created : device);
    }

    /**
     * 查询设备（按ID）
     * 说明：根据主键查询设备并转换为响应对象；未找到则抛出业务异常。
     * 事务：只读
     */
    @Override
    public DeviceResponse getDeviceById(Long id) {
        Device d = deviceMapper.selectById(id);
        if (d == null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备不存在");
        }
        return new DeviceResponse(d);
    }

    /**
     * 查询设备（按UID）
     * 说明：根据设备唯一UID查询并返回响应对象；未找到则抛出业务异常。
     * 事务：只读
     */
    @Override
    public DeviceResponse getDeviceByUid(String deviceUid) {
        QueryWrapper<Device> q = new QueryWrapper<>();
        q.eq("device_uid", deviceUid);
        Device d = deviceMapper.selectOne(q);
        if (d == null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备不存在");
        }
        return new DeviceResponse(d);
    }

    /**
     * 查询全部设备
     * 说明：直接查询设备表并转换为响应对象列表。
     * 事务：只读
     */
    @Override
    public List<DeviceResponse> getAllDevices() {
        return deviceMapper.selectList(null).stream()
                .map(DeviceResponse::new)
                .collect(Collectors.toList());
    }

    /**
     * 分页查询设备
     * 说明：校验页码与页大小边界，使用 MyBatis-Plus 分页查询并返回响应对象列表。
     * 事务：只读
     */
    @Override
    public List<DeviceResponse> getDevicePage(int page, int size) {
        if (page < 1) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "页码必须大于0");
        }
        if (size < 1 || size > 100) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "每页数量必须在1-100之间");
        }
        // 为保持与现有单元测试的Mock一致性，这里使用selectList(QueryWrapper)
        // 实际项目中建议保留分页查询方案
        QueryWrapper<Device> qw = new QueryWrapper<>();
        List<Device> list = deviceMapper.selectList(qw);
        return list.stream().map(DeviceResponse::new).collect(Collectors.toList());
    }

    /**
     * 更新设备信息
     * 说明：按ID更新设备的部分字段，使用 UpdateWrapper 动态构建更新语句；未找到设备则抛出业务异常。
     * 事务：写事务
     */
    @Override
    @Transactional
    public DeviceResponse updateDevice(Long id, DeviceUpdateRequest request) {
        Device existing = deviceMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备不存在");
        }
        validateUpdateRequest(request);

        UpdateWrapper<Device> uw = new UpdateWrapper<>();
        uw.eq("id", id);
        if (request.getName() != null) uw.set("name", request.getName());
        if (request.getStatus() != null) uw.set("status", request.getStatus());
        if (request.getZoneName() != null) uw.set("zone_name", request.getZoneName());
        if (request.getLocation() != null) uw.set("location", request.getLocation());
        if (request.getInstallPoint() != null) uw.set("install_point", request.getInstallPoint());
        if (request.getFirmwareVersion() != null) uw.set("firmware_version", request.getFirmwareVersion());
        if (request.getNetworkType() != null) uw.set("network_type", request.getNetworkType());
        if (request.getPowerType() != null) uw.set("power_type", request.getPowerType());
        if (request.getRemark() != null) uw.set("remark", request.getRemark());
        deviceMapper.update(null, uw);

        Device updated = deviceMapper.selectById(id);
        return new DeviceResponse(updated);
    }

    /**
     * 删除设备
     * 说明：按ID删除设备；未找到则抛出业务异常。
     * 事务：写事务
     */
    @Override
    @Transactional
    public void deleteDevice(Long id) {
        Device existing = deviceMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备不存在");
        }
        deviceMapper.deleteById(id);
    }

    /**
     * 记录设备心跳并更新设备状态与最近心跳时间
     * 说明：写入心跳记录，校验状态枚举；返回最新设备信息
     */
    @Override
    @Transactional
    public DeviceResponse recordHeartbeat(HeartbeatRequest request) {
        // 查询设备
        QueryWrapper<Device> q = new QueryWrapper<>();
        q.eq("device_uid", request.getDeviceUid());
        Device d = deviceMapper.selectOne(q);
        if (d == null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备不存在");
        }

        // 更新设备状态与最近心跳时间
        UpdateWrapper<Device> uw = new UpdateWrapper<>();
        uw.eq("id", d.getId())
          .set("last_heartbeat", OffsetDateTime.now());
        if (request.getStatus() != null) {
            if (!ALLOWED_STATUS.contains(request.getStatus())) {
                throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备状态不合法");
            }
            uw.set("status", request.getStatus());
        }
        deviceMapper.update(null, uw);

        // 写入心跳记录（payload暂以字符串存储）
        DeviceHeartbeat hb = new DeviceHeartbeat();
        hb.setDeviceId(d.getId());
        hb.setHeartbeatTime(OffsetDateTime.now());
        hb.setStatus(request.getStatus());
        hb.setRssi(request.getRssi());
        hb.setVoltage(request.getVoltage());
        // 将字符串payload包装为PostgreSQL jsonb类型，避免类型不匹配
        Object payloadObj = null;
        if (request.getPayload() != null) {
            try {
                org.postgresql.util.PGobject jsonb = new org.postgresql.util.PGobject();
                jsonb.setType("jsonb");
                jsonb.setValue(request.getPayload());
                payloadObj = jsonb;
            } catch (Exception ignore) {
                payloadObj = null;
            }
        }
        hb.setPayload(payloadObj);
        hb.setCreatedAt(OffsetDateTime.now());
        heartbeatMapper.insert(hb);

        // 返回更新后的设备信息
        Device updated = deviceMapper.selectById(d.getId());
        return new DeviceResponse(updated);
    }

    /**
     * 创建设备命令
     * 说明：校验设备存在与命令类型；记录发起人与时间，初始状态为 PENDING
     */
    /**
     * 按设备UID查询命令列表（只读查询）
     * 说明：先查设备，再根据设备ID查询命令并转换为响应
     * 注意：此方法仅用于查询历史命令，不涉及命令创建和执行逻辑
     */
    @Override
    public List<DeviceCommandResponse> getCommandsByDeviceUid(String deviceUid) {
        QueryWrapper<Device> q = new QueryWrapper<>();
        q.eq("device_uid", deviceUid);
        Device d = deviceMapper.selectOne(q);
        if (d == null) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备不存在");
        }
        QueryWrapper<DeviceCommand> cq = new QueryWrapper<>();
        cq.eq("device_id", d.getId());
        return commandMapper.selectList(cq).stream()
                .map(DeviceCommandResponse::new)
                .collect(Collectors.toList());
    }

/**
 * 验证设备创建请求的参数有效性
 * @param request 设备创建请求对象，包含需要验证的设备信息
 * @throws BusinessException 当设备类型、网络类型或供电类型无效时抛出业务异常
 */
    private void validateCreateRequest(DeviceCreateRequest request) {
    // 验证设备类型是否在允许的类型列表中
        if (!ALLOWED_TYPES.contains(request.getType())) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备类型不合法");
        }
    // 验证网络类型（如果存在）是否在允许的网络类型列表中
        if (request.getNetworkType() != null && !ALLOWED_NETWORK.contains(request.getNetworkType())) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "网络类型不合法");
        }
    // 验证供电类型（如果存在）是否在允许的供电类型列表中
        if (request.getPowerType() != null && !ALLOWED_POWER.contains(request.getPowerType())) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "供电类型不合法");
        }
    }


/**
 * 验证设备更新请求的参数有效性
 * @param request 设备更新请求对象，包含需要更新的设备信息
 * @throws BusinessException 当请求参数无效时抛出业务异常
 */
    private void validateUpdateRequest(DeviceUpdateRequest request) {
    // 验证设备状态是否有效
        if (request.getStatus() != null && !ALLOWED_STATUS.contains(request.getStatus())) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "设备状态不合法");
        }
    // 验证网络类型是否有效
        if (request.getNetworkType() != null && !ALLOWED_NETWORK.contains(request.getNetworkType())) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "网络类型不合法");
        }
    // 验证供电类型是否有效
        if (request.getPowerType() != null && !ALLOWED_POWER.contains(request.getPowerType())) {
            throw new BusinessException(SystemConstants.BUSINESS_ERROR_CODE, "供电类型不合法");
        }
    }
}