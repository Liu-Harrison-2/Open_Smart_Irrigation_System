package com.strawberry.irrigation.module_control.config;

import com.strawberry.irrigation.module_control.dao.IrrigationStrategyMapper;
import com.strawberry.irrigation.module_control.entity.IrrigationStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

/**
 * 启动初始化：当灌溉策略表为空时，插入至少一个 EDGE_AI 与 RULE_BASED 默认策略，
 * 以避免“未找到Edge AI策略”等错误并便于首次运行验证。
 */
@Slf4j
@Component
@Order(100)
@RequiredArgsConstructor
public class StrategyBootstrap implements CommandLineRunner {

    private final IrrigationStrategyMapper strategyMapper;

    @Override
    public void run(String... args) {
        try {
            Long count = strategyMapper.selectCount(null);
            if (count != null && count > 0) {
                log.info("策略表已有数据（{} 条），跳过初始化。", count);
                return;
            }

            log.info("策略表为空，插入默认策略样例（EDGE_AI 与 RULE_BASED）。");
            OffsetDateTime now = OffsetDateTime.now();

            // 插入一个 EDGE_AI 策略
            IrrigationStrategy edge = new IrrigationStrategy();
            edge.setStrategyName("Default Edge AI");
            edge.setStrategyType("EDGE_AI");
            edge.setConfiguration("{\"thresholds\":{\"soilMoistureMin\":20,\"temperatureMin\":15}}");
            edge.setIsEnabled(true);
            edge.setPriority(5);
            edge.setMinIrrigationIntervalHours(2);
            edge.setMaxIrrigationDurationMinutes(30);
            edge.setAiModelPath("/models/edge-ai.bin");
            edge.setAiModelVersion("edge_v1");
            edge.setAiConfidenceThreshold(0.7);
            edge.setCreatedAt(now);
            edge.setUpdatedAt(now);
            edge.setUsageCount(0L);
            edge.setSuccessRate(0.0);
            edge.setIsDefault(false);
            edge.setVersion(1);
            edge.setRemarks("Seeded EDGE_AI strategy");
            strategyMapper.insert(edge);

            // 插入一个规则策略并设为默认
            IrrigationStrategy rule = new IrrigationStrategy();
            rule.setStrategyName("Default Rule Based");
            rule.setStrategyType("RULE_BASED");
            rule.setConfiguration("{\"rules\":{\"soilMoisture\":30,\"temperature\":15}}");
            rule.setIsEnabled(true);
            rule.setPriority(4);
            rule.setMinIrrigationIntervalHours(2);
            rule.setMaxIrrigationDurationMinutes(20);
            rule.setCreatedAt(now);
            rule.setUpdatedAt(now);
            rule.setUsageCount(0L);
            rule.setSuccessRate(0.0);
            rule.setIsDefault(true);
            rule.setVersion(1);
            rule.setRemarks("Seeded RULE_BASED default strategy");
            strategyMapper.insert(rule);

            log.info("默认策略插入完成：EDGE_AI(ID={})，RULE_BASED(ID={})", edge.getId(), rule.getId());
        } catch (Exception e) {
            log.warn("策略初始化失败: {}", e.getMessage(), e);
        }
    }
}