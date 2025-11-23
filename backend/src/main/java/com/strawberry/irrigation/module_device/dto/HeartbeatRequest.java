package com.strawberry.irrigation.module_device.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

/**
 * 设备心跳上报请求
 * 说明：用于接收设备端上报的状态、信号、电压与载荷。
 */
@Data
public class HeartbeatRequest {
    /**
     * 目标设备的唯一标识（UID）
     * 说明：用于绑定设备和心跳关联；不能为空。
     */
    @NotBlank(message = "设备UID不能为空")
    private String deviceUid;

    /**
     * 心跳时设备状态（ONLINE/OFFLINE/INACTIVE/FAULT）
     */
    private String status;

    /**
     * 信号强度（RSSI）
     */
    private Integer rssi;

    /**
     * 设备电压（单位：伏）
     */
    private Double voltage;

    /**
     * 原始心跳载荷（JSON字符串）
     * 说明：用于携带额外的上报信息。
     */
    private String payload;
}