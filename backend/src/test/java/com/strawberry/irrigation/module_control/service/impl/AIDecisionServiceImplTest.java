package com.strawberry.irrigation.module_control.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.irrigation.module_control.dao.AIDecisionLogMapper;
import com.strawberry.irrigation.module_control.entity.AIDecisionLog;
import com.strawberry.irrigation.module_control.service.IrrigationStrategyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.strawberry.irrigation.module_device.service.DeviceService;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIDecisionServiceImplTest {

    @Mock
    private AIDecisionLogMapper aiDecisionLogMapper;
    @Mock
    private IrrigationStrategyService strategyService;
    @Mock
    private org.springframework.web.client.RestTemplate restTemplate;
    @Mock
    private DeviceService deviceService;

    private ObjectMapper objectMapper;
    private AIDecisionServiceImpl service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new AIDecisionServiceImpl(
                aiDecisionLogMapper,
                strategyService,
                deviceService,
                restTemplate,
                objectMapper
        );
    }

    @Test
    void testGetDecisionHistoryReturnsList() {
        AIDecisionLog l1 = new AIDecisionLog(); l1.setId(1L); l1.setDeviceUid("d1"); l1.setDecisionType("EDGE_AI"); l1.setCreatedAt(OffsetDateTime.now());
        AIDecisionLog l2 = new AIDecisionLog(); l2.setId(2L); l2.setDeviceUid("d1"); l2.setDecisionType("EDGE_AI"); l2.setCreatedAt(OffsetDateTime.now().minusMinutes(1));
        when(aiDecisionLogMapper.selectList(any())).thenReturn(List.of(l1, l2));

        List<AIDecisionLog> res = service.getDecisionHistory("d1", "EDGE_AI", OffsetDateTime.now().minusDays(1), OffsetDateTime.now());
        assertEquals(2, res.size());
        assertEquals(1L, res.get(0).getId());
    }

    @Test
    void testGetModelPerformanceAggregates() {
        AIDecisionLog a = new AIDecisionLog(); a.setConfidenceScore(0.8); a.setProcessingTimeMs(100L); a.setUserAccepted(true);
        AIDecisionLog b = new AIDecisionLog(); b.setConfidenceScore(0.6); b.setProcessingTimeMs(200L); b.setUserAccepted(false);
        AIDecisionLog c = new AIDecisionLog(); c.setConfidenceScore(1.0); c.setProcessingTimeMs(300L); c.setUserAccepted(true);
        when(aiDecisionLogMapper.selectList(any())).thenReturn(List.of(a, b, c));

        var perf = service.getModelPerformance("v1", OffsetDateTime.now().minusDays(1), OffsetDateTime.now());
        assertEquals("v1", perf.getModelVersion());
        assertEquals(3, perf.getTotalDecisions());
        assertEquals( (0.8 + 0.6 + 1.0) / 3.0, perf.getAverageConfidence(), 1e-6);
        assertEquals(200L, perf.getAverageProcessingTimeMs());
        assertEquals(2.0/3.0, perf.getAccuracyRate(), 1e-6);
    }
}