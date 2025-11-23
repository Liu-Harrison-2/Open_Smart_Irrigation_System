package com.strawberry.irrigation.module_device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 设备控制命令实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("device_commands")
public class DeviceCommand {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 关联设备ID
     */
    @TableField("device_id")
    private Long deviceId;

    /**
     * 命令类型（如：OPEN_VALVE/CLOSE_VALVE/SET_MODE 等）
     */
    @TableField("command_type")
    private String commandType;

    /**
     * 命令负载（JSON对象），用于携带参数
     */
    @TableField("command_payload")
    private Object commandPayload; // JSONB类型，存储JSON对象

    /**
     * 命令状态
     * 取值：PENDING（待下发）/SENT（已下发）/ACKED（已确认）/FAILED（失败）/CANCELLED（取消）
     */
    @TableField("status")
    private String status; // PENDING/SENT/ACKED/FAILED/CANCELLED

    /**
     * 发起人用户ID
     */
    @TableField("requested_by")
    private Long requestedBy;

    /**
     * 命令创建时间（发起时间）
     */
    @TableField("requested_at")
    private OffsetDateTime requestedAt;

    /**
     * 命令下发时间（由系统或网关记录）
     */
    @TableField("sent_at")
    private OffsetDateTime sentAt;

    /**
     * 设备确认时间（收到命令并反馈）
     */
    @TableField("acked_at")
    private OffsetDateTime ackedAt;

    /**
     * 结果信息或错误描述（可选）
     */
    @TableField("result_message")
    private String resultMessage;
}