package com.strawberry.irrigation.module_control.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.strawberry.irrigation.module_control.dao.IrrigationCommandMapper;
import com.strawberry.irrigation.module_control.entity.IrrigationCommand;
import com.strawberry.irrigation.module_control.service.AIDecisionService;
import com.strawberry.irrigation.module_control.service.IrrigationStrategyService;
import com.strawberry.irrigation.module_control.service.MQTTCommandService;
import com.strawberry.irrigation.module_device.service.DeviceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IrrigationCommandServiceImplTest {

    @Mock
    private IrrigationCommandMapper irrigationCommandMapper;
    @Mock
    private AIDecisionService aiDecisionService;
    @Mock
    private MQTTCommandService mqttCommandService;
    @Mock
    private IrrigationStrategyService strategyService;
    @Mock
    private DeviceService deviceService;

    private ObjectMapper objectMapper;
    private IrrigationCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new IrrigationCommandServiceImpl(
                irrigationCommandMapper,
                aiDecisionService,
                mqttCommandService,
                strategyService,
                deviceService,
                objectMapper
        );
    }

    @Test
    void testGetCommandStatisticsCounts() {
        String deviceUid = "dev-001";
        OffsetDateTime start = OffsetDateTime.now().minusDays(1);
        OffsetDateTime end = OffsetDateTime.now();

        IrrigationCommand c1 = new IrrigationCommand();
        c1.setId(1L); c1.setDeviceUid(deviceUid); c1.setStatus("COMPLETED"); c1.setAiDecisionType("EDGE_AI"); c1.setRequestedAt(start.plusHours(1));
        IrrigationCommand c2 = new IrrigationCommand();
        c2.setId(2L); c2.setDeviceUid(deviceUid); c2.setStatus("FAILED"); c2.setAiDecisionType("WEATHER_AI"); c2.setRequestedAt(start.plusHours(2));
        IrrigationCommand c3 = new IrrigationCommand();
        c3.setId(3L); c3.setDeviceUid(deviceUid); c3.setStatus("PENDING"); c3.setAiDecisionType("RULE_BASED"); c3.setRequestedAt(start.plusHours(3));
        IrrigationCommand c4 = new IrrigationCommand();
        c4.setId(4L); c4.setDeviceUid(deviceUid); c4.setStatus("SENT"); c4.setAiDecisionType("EDGE_AI"); c4.setRequestedAt(start.plusHours(4));

        when(irrigationCommandMapper.selectList(any())).thenReturn(List.of(c1, c2, c3, c4));

        Map<String, Object> stats = service.getCommandStatistics(deviceUid, start, end);
        assertEquals(4L, stats.get("totalCommands"));
        assertEquals(1L, stats.get("successfulCommands"));
        assertEquals(1L, stats.get("failedCommands"));
        assertEquals(2L, stats.get("pendingCommands"));
        assertEquals(0.25, (Double) stats.get("successRate"), 1e-6);

        @SuppressWarnings("unchecked")
        Map<String, Long> aiStats = (Map<String, Long>) stats.get("aiDecisionStats");
        assertEquals(2L, aiStats.get("EDGE_AI"));
        assertEquals(1L, aiStats.get("WEATHER_AI"));
        assertEquals(1L, aiStats.get("RULE_BASED"));
    }

    @Test
    void testGetCommandHistoryLimit() {
        String deviceUid = "dev-002";
        IrrigationCommand a = new IrrigationCommand(); a.setId(1L); a.setDeviceUid(deviceUid); a.setRequestedAt(OffsetDateTime.now());
        IrrigationCommand b = new IrrigationCommand(); b.setId(2L); b.setDeviceUid(deviceUid); b.setRequestedAt(OffsetDateTime.now().minusHours(1));
        IrrigationCommand c = new IrrigationCommand(); c.setId(3L); c.setDeviceUid(deviceUid); c.setRequestedAt(OffsetDateTime.now().minusHours(2));

        when(irrigationCommandMapper.selectList(any())).thenReturn(List.of(a, b, c));

        List<IrrigationCommand> history = service.getCommandHistory(deviceUid, 2);
        assertEquals(2, history.size());
        assertEquals(1L, history.get(0).getId());
        assertEquals(2L, history.get(1).getId());
    }

    @Test
    void testHandleDeviceAckSuccess() {
        String deviceUid = "dev-003";
        String mqttId = "mqtt-123";
        IrrigationCommand sent = new IrrigationCommand();
        sent.setId(10L); sent.setDeviceUid(deviceUid); sent.setStatus("SENT"); sent.setMqttMessageId(mqttId);

        when(irrigationCommandMapper.selectList(any())).thenReturn(List.of(sent));
        when(irrigationCommandMapper.selectById(10L)).thenReturn(sent);

        Map<String, Object> ack = new HashMap<>();
        ack.put("status", "SUCCESS");
        ack.put("message", "ok");

        service.handleDeviceAck(deviceUid, mqttId, ack);

        ArgumentCaptor<IrrigationCommand> captor = ArgumentCaptor.forClass(IrrigationCommand.class);
        verify(irrigationCommandMapper, atLeastOnce()).updateById(captor.capture());
        IrrigationCommand updated = captor.getValue();
        assertEquals("COMPLETED", updated.getStatus());
        assertTrue(updated.getResultMessage().contains("设备确认执行成功"));
    }

    @Test
    void testHandleDeviceStatusUpdateOfflineMarksFailed() {
        String deviceUid = "dev-004";
        IrrigationCommand s1 = new IrrigationCommand(); s1.setId(21L); s1.setDeviceUid(deviceUid); s1.setStatus("SENT");
        IrrigationCommand s2 = new IrrigationCommand(); s2.setId(22L); s2.setDeviceUid(deviceUid); s2.setStatus("SENT");

        when(irrigationCommandMapper.selectList(any())).thenReturn(List.of(s1, s2));
        when(irrigationCommandMapper.selectById(21L)).thenReturn(s1);
        when(irrigationCommandMapper.selectById(22L)).thenReturn(s2);

        Map<String, Object> statusData = Map.of("status", "OFFLINE");
        service.handleDeviceStatusUpdate(deviceUid, statusData);

        ArgumentCaptor<IrrigationCommand> captor = ArgumentCaptor.forClass(IrrigationCommand.class);
        verify(irrigationCommandMapper, atLeast(2)).updateById(captor.capture());
        List<IrrigationCommand> updated = captor.getAllValues();
        assertTrue(updated.stream().allMatch(cmd -> "FAILED".equals(cmd.getStatus())));
    }
}