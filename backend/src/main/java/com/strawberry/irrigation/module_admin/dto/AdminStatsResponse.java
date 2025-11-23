package com.strawberry.irrigation.module_admin.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理员统计数据响应 DTO
 * 
 * 通俗解释：这是“管理总览”的数字汇总。
 * 专业解释：承载用户与设备的关键统计信息，用于管理看板与报表。
 * 项目中怎么用：AdminController 返回该对象给前端展示。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminStatsResponse {
    // 用户总数
    private long userTotal;
    // 管理员数量
    private long adminCount;
    // 农户数量
    private long farmerCount;
    // 用户状态分布
    private long activeCount;
    private long inactiveCount;
    private long bannedCount;
    // 在线设备数量
    private long deviceOnlineCount;
}