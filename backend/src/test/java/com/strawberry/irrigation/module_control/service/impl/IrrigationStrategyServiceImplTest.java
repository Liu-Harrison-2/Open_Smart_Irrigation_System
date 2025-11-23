package com.strawberry.irrigation.module_control.service.impl;

import com.strawberry.irrigation.module_control.dao.IrrigationStrategyMapper;
import com.strawberry.irrigation.module_control.entity.IrrigationStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IrrigationStrategyServiceImplTest {

    @Mock
    private IrrigationStrategyMapper strategyMapper;

    private IrrigationStrategyServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new IrrigationStrategyServiceImpl(strategyMapper);
    }

    @Test
    void testUpdateStrategySuccessRateComputesRate() {
        IrrigationStrategy s = new IrrigationStrategy();
        s.setId(100L);
        s.setUsageCount(10L);
        s.setSuccessRate(0.7);
        when(strategyMapper.selectById(100L)).thenReturn(s);
        when(strategyMapper.update(any(), any())).thenReturn(1);

        boolean ok = service.updateStrategySuccessRate(100L, true);
        assertTrue(ok);

        // 验证更新被调用（成功率计算在服务内部完成并通过 UpdateWrapper 设置到DB）
        verify(strategyMapper, atLeastOnce()).update(any(), any());
    }

    @Test
    void testApplyStrategyDecisionFromSensorData() {
        IrrigationStrategy s = new IrrigationStrategy();
        s.setId(200L);
        s.setIsEnabled(true);
        when(strategyMapper.selectById(200L)).thenReturn(s);
        when(strategyMapper.update(any(), any())).thenReturn(1);

        java.util.Map<String, Object> sensor = new java.util.HashMap<>();
        sensor.put("soilMoisture", 20.0);
        sensor.put("temperature", 35.0);
        var result = service.applyStrategy(200L, "VALVE_001", sensor);
        assertTrue(result.isShouldIrrigate());
        assertEquals(600, result.getRecommendedDuration());
        assertEquals(0.5, result.getRecommendedIntensity(), 1e-6);

        // 验证使用次数更新被调用
        verify(strategyMapper, atLeastOnce()).update(any(), any());
    }
}