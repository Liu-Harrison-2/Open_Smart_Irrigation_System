package com.strawberry.irrigation.module_control.dto.common;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.Map;

/**
 * 传感器数据通用DTO
 * 用于统一传感器数据结构，避免重复定义
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Data
public class SensorData {
    
    /**
     * 土壤湿度 (%)
     * 范围：0-100
     */
    @DecimalMin(value = "0.0", message = "土壤湿度不能小于0%")
    @DecimalMax(value = "100.0", message = "土壤湿度不能大于100%")
    private Double soilMoisture;
    
    /**
     * 环境温度 (°C)
     * 范围：-40 到 80
     */
    @DecimalMin(value = "-40.0", message = "环境温度不能小于-40°C")
    @DecimalMax(value = "80.0", message = "环境温度不能大于80°C")
    private Double temperature;
    
    /**
     * 环境湿度 (%)
     * 范围：0-100
     */
    @DecimalMin(value = "0.0", message = "环境湿度不能小于0%")
    @DecimalMax(value = "100.0", message = "环境湿度不能大于100%")
    private Double humidity;
    
    /**
     * 光照强度 (lux)
     * 范围：0-100000
     */
    @DecimalMin(value = "0.0", message = "光照强度不能小于0 lux")
    @DecimalMax(value = "100000.0", message = "光照强度不能大于100000 lux")
    private Double lightIntensity;
    
    /**
     * 土壤pH值
     * 范围：0-14
     */
    @DecimalMin(value = "0.0", message = "土壤pH值不能小于0")
    @DecimalMax(value = "14.0", message = "土壤pH值不能大于14")
    private Double soilPh;
    
    /**
     * 土壤电导率 (μS/cm)
     * 用于判断土壤肥力
     */
    @DecimalMin(value = "0.0", message = "土壤电导率不能小于0 μS/cm")
    private Double soilConductivity;
    
    /**
     * 风速 (m/s)
     */
    @DecimalMin(value = "0.0", message = "风速不能小于0 m/s")
    @DecimalMax(value = "100.0", message = "风速不能大于100 m/s")
    private Double windSpeed;
    
    /**
     * 大气压力 (hPa)
     */
    @DecimalMin(value = "800.0", message = "大气压力不能小于800 hPa")
    @DecimalMax(value = "1200.0", message = "大气压力不能大于1200 hPa")
    private Double atmosphericPressure;
    
    /**
     * 其他传感器数据
     * 用于扩展自定义传感器数据
     */
    private Map<String, Object> additionalData;
    
    /**
     * 数据采集时间戳
     */
    @Min(value = 0, message = "时间戳不能为负数")
    private Long timestamp;
    
    /**
     * 数据质量评分 (0.0-1.0)
     * 用于评估传感器数据的可靠性
     */
    @DecimalMin(value = "0.0", message = "数据质量评分不能小于0.0")
    @DecimalMax(value = "1.0", message = "数据质量评分不能大于1.0")
    private Double dataQuality;
}