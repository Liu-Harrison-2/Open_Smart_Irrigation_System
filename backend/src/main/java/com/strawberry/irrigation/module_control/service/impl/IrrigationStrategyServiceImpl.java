package com.strawberry.irrigation.module_control.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.strawberry.irrigation.module_control.entity.IrrigationStrategy;
import com.strawberry.irrigation.module_control.dao.IrrigationStrategyMapper;
import com.strawberry.irrigation.module_control.service.IrrigationStrategyService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 灌溉策略服务实现类
 * 负责灌溉策略的管理和应用功能
 * 
 * @author Strawberry Team
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IrrigationStrategyServiceImpl implements IrrigationStrategyService {

    private final IrrigationStrategyMapper strategyMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public IrrigationStrategy createStrategy(IrrigationStrategy strategy) {
        log.info("创建灌溉策略: {}", strategy.getStrategyName());
        
        // 设置创建时间
        strategy.setCreatedAt(OffsetDateTime.now());
        strategy.setUpdatedAt(OffsetDateTime.now());
        
        // 如果未设置优先级，默认为5
        if (strategy.getPriority() == null) {
            strategy.setPriority(5);
        }
        
        // 如果未设置启用状态，默认为启用
        if (strategy.getIsEnabled() == null) {
            strategy.setIsEnabled(true);
        }
        
        strategyMapper.insert(strategy);
        log.info("策略创建成功，ID: {}", strategy.getId());
        
        return strategy;
    }

    @Override
    public IrrigationStrategy updateStrategy(Long strategyId, IrrigationStrategy strategy) {
        log.info("更新灌溉策略，ID: {}", strategyId);
        
        IrrigationStrategy existingStrategy = strategyMapper.selectById(strategyId);
        if (existingStrategy == null) {
            throw new RuntimeException("策略不存在，ID: " + strategyId);
        }
        
        // 更新字段
        strategy.setId(strategyId);
        strategy.setUpdatedAt(OffsetDateTime.now());
        
        strategyMapper.updateById(strategy);
        log.info("策略更新成功，ID: {}", strategyId);
        
        return strategyMapper.selectById(strategyId);
    }

    @Override
    public boolean deleteStrategy(Long strategyId) {
        log.info("删除灌溉策略，ID: {}", strategyId);
        
        IrrigationStrategy strategy = strategyMapper.selectById(strategyId);
        if (strategy == null) {
            log.warn("策略不存在，ID: {}", strategyId);
            return false;
        }
        
        int result = strategyMapper.deleteById(strategyId);
        boolean success = result > 0;
        
        if (success) {
            log.info("策略删除成功，ID: {}", strategyId);
        } else {
            log.error("策略删除失败，ID: {}", strategyId);
        }
        
        return success;
    }

    @Override
    public IrrigationStrategy getStrategyById(Long strategyId) {
        log.debug("获取策略详情，ID: {}", strategyId);
        return strategyMapper.selectById(strategyId);
    }

    @Override
    public List<IrrigationStrategy> getEnabledStrategies() {
        log.debug("获取所有启用的策略");
        LambdaQueryWrapper<IrrigationStrategy> qw = Wrappers.lambdaQuery();
        qw.eq(IrrigationStrategy::getIsEnabled, true)
          .orderByAsc(IrrigationStrategy::getPriority);
        return strategyMapper.selectList(qw);
    }

    @Override
    public List<IrrigationStrategy> getStrategiesByType(String strategyType) {
        log.debug("根据类型获取策略: {}", strategyType);
        LambdaQueryWrapper<IrrigationStrategy> qw = Wrappers.lambdaQuery();
        qw.eq(IrrigationStrategy::getStrategyType, strategyType)
          .eq(IrrigationStrategy::getIsEnabled, true)
          .orderByAsc(IrrigationStrategy::getPriority);
        return strategyMapper.selectList(qw);
    }

    // 额外查询方法（非接口定义），保留供内部使用
    public List<IrrigationStrategy> getStrategiesByDeviceType(String deviceType) {
        log.debug("根据设备类型获取策略: {}", deviceType);
        LambdaQueryWrapper<IrrigationStrategy> qw = Wrappers.lambdaQuery();
        qw.eq(IrrigationStrategy::getIsEnabled, true)
          .and(w -> w.eq(IrrigationStrategy::getApplicableDeviceTypes, "ALL")
                     .or()
                     .like(IrrigationStrategy::getApplicableDeviceTypes, deviceType))
          .orderByAsc(IrrigationStrategy::getPriority);
        return strategyMapper.selectList(qw);
    }

    public List<IrrigationStrategy> getStrategiesByCropType(String cropType) {
        log.debug("根据作物类型获取策略: {}", cropType);
        LambdaQueryWrapper<IrrigationStrategy> qw = Wrappers.lambdaQuery();
        qw.eq(IrrigationStrategy::getIsEnabled, true)
          .and(w -> w.isNull(IrrigationStrategy::getApplicableCropTypes)
                     .or()
                     .eq(IrrigationStrategy::getApplicableCropTypes, "")
                     .or()
                     .like(IrrigationStrategy::getApplicableCropTypes, cropType))
          .orderByAsc(IrrigationStrategy::getPriority);
        return strategyMapper.selectList(qw);
    }

    @Override
    public StrategyDecisionResult applyStrategy(Long strategyId, String deviceUid, Map<String, Object> sensorData) {
        log.info("应用策略 - 策略ID: {}, 设备: {}", strategyId, deviceUid);

        IrrigationStrategy strategy = strategyMapper.selectById(strategyId);
        if (strategy == null) {
            log.warn("策略不存在，ID: {}", strategyId);
            return new StrategyDecisionResult();
        }

        StrategyDecisionResult result = new StrategyDecisionResult();
        result.setStrategyId(strategy.getId());
        result.setStrategyName(strategy.getStrategyName());
        result.setDecision("EVALUATED");

        try {
            // 简化的决策示例：根据传感器数据给出建议
            Double soilMoisture = sensorData != null ? (Double) sensorData.getOrDefault("soilMoisture", null) : null;
            Double temperature = sensorData != null ? (Double) sensorData.getOrDefault("temperature", null) : null;

            boolean shouldIrrigate = soilMoisture != null && soilMoisture < 30.0 && (temperature == null || temperature > 15.0);
            result.setShouldIrrigate(shouldIrrigate);
            result.setRecommendedDuration(shouldIrrigate ? 600 : 0); // 秒
            result.setRecommendedIntensity(shouldIrrigate ? 0.5 : 0.0);
            result.setReason("基于传感器数据的简单规则评估");
            result.setConfidence(shouldIrrigate ? 0.9 : 0.6);

            // 更新使用统计：使用次数+1，更新时间/最后使用时间
            OffsetDateTime now = OffsetDateTime.now();
            UpdateWrapper<IrrigationStrategy> uw = new UpdateWrapper<>();
            uw.eq("id", strategy.getId())
              .set("updated_at", now)
              .setSql("usage_count = COALESCE(usage_count, 0) + 1");
            strategyMapper.update(null, uw);
        } catch (Exception e) {
            log.error("应用策略时发生错误: {}", e.getMessage(), e);
            result.setShouldIrrigate(false);
            result.setRecommendedDuration(0);
            result.setRecommendedIntensity(0.0);
            result.setReason("策略评估异常: " + e.getMessage());
            result.setConfidence(0.0);
        }

        return result;
    }

    public boolean enableStrategy(Long strategyId) {
        log.info("启用策略，ID: {}", strategyId);
        
        IrrigationStrategy strategy = strategyMapper.selectById(strategyId);
        if (strategy == null) {
            log.warn("策略不存在，ID: {}", strategyId);
            return false;
        }
        
        strategy.setIsEnabled(true);
        strategy.setUpdatedAt(OffsetDateTime.now());
        
        int result = strategyMapper.updateById(strategy);
        boolean success = result > 0;
        
        if (success) {
            log.info("策略启用成功，ID: {}", strategyId);
        } else {
            log.error("策略启用失败，ID: {}", strategyId);
        }
        
        return success;
    }

    public boolean disableStrategy(Long strategyId) {
        log.info("禁用策略，ID: {}", strategyId);
        
        IrrigationStrategy strategy = strategyMapper.selectById(strategyId);
        if (strategy == null) {
            log.warn("策略不存在，ID: {}", strategyId);
            return false;
        }
        
        strategy.setIsEnabled(false);
        strategy.setUpdatedAt(OffsetDateTime.now());
        
        int result = strategyMapper.updateById(strategy);
        boolean success = result > 0;
        
        if (success) {
            log.info("策略禁用成功，ID: {}", strategyId);
        } else {
            log.error("策略禁用失败，ID: {}", strategyId);
        }
        
        return success;
    }

    public List<IrrigationStrategy> getAllStrategies() {
        log.debug("获取所有策略");
        return strategyMapper.selectList(null);
    }

    public long getStrategyCount() {
        log.debug("获取策略总数");
        return strategyMapper.selectCount(null);
    }

    public long getEnabledStrategyCount() {
        log.debug("获取启用策略数量");
        return getEnabledStrategies().size();
    }

    @Override
    public IrrigationStrategy selectBestStrategy(String deviceUid, String deviceType, String cropType, String season) {
        log.info("选择最佳策略 - 设备: {}, 设备类型: {}, 作物: {}, 季节: {}", deviceUid, deviceType, cropType, season);
        LambdaQueryWrapper<IrrigationStrategy> qw = Wrappers.lambdaQuery();
        qw.eq(IrrigationStrategy::getIsEnabled, true)
          .and(w -> w.eq(IrrigationStrategy::getApplicableDeviceTypes, "ALL")
                     .or()
                     .like(IrrigationStrategy::getApplicableDeviceTypes, deviceType))
          .and(w -> w.isNull(IrrigationStrategy::getApplicableCropTypes)
                     .or()
                     .eq(IrrigationStrategy::getApplicableCropTypes, "")
                     .or()
                     .like(IrrigationStrategy::getApplicableCropTypes, cropType))
          .and(w -> w.eq(IrrigationStrategy::getApplicableSeasons, "ALL")
                     .or()
                     .like(IrrigationStrategy::getApplicableSeasons, season))
          .orderByAsc(IrrigationStrategy::getPriority)
          .orderByDesc(IrrigationStrategy::getSuccessRate);
        List<IrrigationStrategy> candidates = strategyMapper.selectList(qw);
        IrrigationStrategy best = candidates.isEmpty() ? null : candidates.get(0);
        if (best != null) {
            log.info("最佳策略: {} (类型: {}, 优先级: {})", best.getStrategyName(), best.getStrategyType(), best.getPriority());
        } else {
            log.warn("未找到匹配的最佳策略，返回默认策略");
            best = getDefaultStrategy();
            if (best == null) {
                LambdaQueryWrapper<IrrigationStrategy> topQ = Wrappers.lambdaQuery();
                topQ.eq(IrrigationStrategy::getIsEnabled, true)
                    .orderByAsc(IrrigationStrategy::getPriority);
                List<IrrigationStrategy> list = strategyMapper.selectList(topQ);
                best = list.isEmpty() ? null : list.get(0);
            }
        }
        return best;
    }

    @Override
    public IrrigationStrategy getDefaultStrategy() {
        LambdaQueryWrapper<IrrigationStrategy> qw = Wrappers.lambdaQuery();
        qw.eq(IrrigationStrategy::getIsDefault, true)
          .eq(IrrigationStrategy::getIsEnabled, true)
          .orderByAsc(IrrigationStrategy::getPriority);
        List<IrrigationStrategy> list = strategyMapper.selectList(qw);
        IrrigationStrategy def = list.isEmpty() ? null : list.get(0);
        if (def == null) {
            LambdaQueryWrapper<IrrigationStrategy> topQ = Wrappers.lambdaQuery();
            topQ.eq(IrrigationStrategy::getIsEnabled, true)
                .orderByAsc(IrrigationStrategy::getPriority);
            List<IrrigationStrategy> all = strategyMapper.selectList(topQ);
            def = all.isEmpty() ? null : all.get(0);
        }
        return def;
    }

    @Override
    public boolean setDefaultStrategy(Long strategyId) {
        log.info("设置默认策略，ID: {}", strategyId);
        OffsetDateTime now = OffsetDateTime.now();
        // 清除所有默认标记
        UpdateWrapper<IrrigationStrategy> clear = new UpdateWrapper<>();
        clear.set("is_default", false)
             .set("updated_at", now);
        strategyMapper.update(null, clear);
        // 设置新的默认策略
        UpdateWrapper<IrrigationStrategy> set = new UpdateWrapper<>();
        set.eq("id", strategyId)
           .set("is_default", true)
           .set("updated_at", now);
        int r = strategyMapper.update(null, set);
        return r > 0;
    }

    @Override
    public boolean toggleStrategy(Long strategyId, boolean enabled) {
        log.info("切换策略启用状态，ID: {}, 启用: {}", strategyId, enabled);
        IrrigationStrategy s = strategyMapper.selectById(strategyId);
        if (s == null) return false;
        s.setIsEnabled(enabled);
        s.setUpdatedAt(OffsetDateTime.now());
        return strategyMapper.updateById(s) > 0;
    }

    @Override
    public StrategyValidationResult validateStrategy(IrrigationStrategy strategy) {
        StrategyValidationResult result = new StrategyValidationResult();
        try {
            boolean valid = strategy != null &&
                    strategy.getStrategyName() != null && !strategy.getStrategyName().isBlank() &&
                    strategy.getStrategyType() != null && !strategy.getStrategyType().isBlank() &&
                    strategy.getPriority() != null && strategy.getPriority() > 0;
            result.setValid(valid);
        } catch (Exception e) {
            log.error("验证策略异常: {}", e.getMessage(), e);
            result.setValid(false);
        }
        return result;
    }

    @Override
    public IrrigationStrategy cloneStrategy(Long strategyId, String newName) {
        log.info("复制策略，源ID: {}, 新名称: {}", strategyId, newName);
        IrrigationStrategy src = strategyMapper.selectById(strategyId);
        if (src == null) {
            log.warn("源策略不存在，ID: {}", strategyId);
            return null;
        }

        IrrigationStrategy copy = new IrrigationStrategy();
        copy.setStrategyName(newName);
        copy.setDescription(src.getDescription());
        copy.setStrategyType(src.getStrategyType());
        copy.setConfiguration(src.getConfiguration());
        copy.setIsEnabled(src.getIsEnabled());
        copy.setPriority(src.getPriority());
        copy.setApplicableDeviceTypes(src.getApplicableDeviceTypes());
        copy.setApplicableCropTypes(src.getApplicableCropTypes());
        copy.setApplicableSeasons(src.getApplicableSeasons());
        copy.setMinIrrigationIntervalHours(src.getMinIrrigationIntervalHours());
        copy.setMaxIrrigationDurationMinutes(src.getMaxIrrigationDurationMinutes());
        copy.setSoilMoistureThresholdMin(src.getSoilMoistureThresholdMin());
        copy.setSoilMoistureThresholdMax(src.getSoilMoistureThresholdMax());
        copy.setTemperatureThresholdMin(src.getTemperatureThresholdMin());
        copy.setTemperatureThresholdMax(src.getTemperatureThresholdMax());
        copy.setAiModelPath(src.getAiModelPath());
        copy.setAiModelVersion(src.getAiModelVersion());
        copy.setAiConfidenceThreshold(src.getAiConfidenceThreshold());
        copy.setWeatherApiConfig(src.getWeatherApiConfig());
        copy.setCreatedBy(src.getCreatedBy());
        copy.setCreatedAt(OffsetDateTime.now());
        copy.setUpdatedAt(OffsetDateTime.now());
        copy.setLastUsedAt(null);
        copy.setUsageCount(0L);
        copy.setSuccessRate(0.0);
        copy.setIsDefault(false);
        copy.setVersion(src.getVersion());
        copy.setRemarks(src.getRemarks());

        strategyMapper.insert(copy);
        return copy;
    }

    @Override
    public List<StrategyUsageStats> getUsageStatistics() {
        LambdaQueryWrapper<IrrigationStrategy> qw = Wrappers.lambdaQuery();
        qw.orderByDesc(IrrigationStrategy::getUsageCount);
        List<IrrigationStrategy> list = strategyMapper.selectList(qw);
        return list.stream().map(s -> {
            StrategyUsageStats r = new StrategyUsageStats();
            r.setStrategyId(s.getId());
            r.setStrategyName(s.getStrategyName());
            r.setStrategyType(s.getStrategyType());
            r.setUsageCount(s.getUsageCount());
            r.setSuccessRate(s.getSuccessRate());
            r.setLastUsedAt(s.getLastUsedAt() == null ? null : s.getLastUsedAt().toString());
            r.setAverageConfidence(null);
            return r;
        }).collect(Collectors.toList());
    }

    @Override
    public boolean updateStrategySuccessRate(Long strategyId, boolean successful) {
        IrrigationStrategy strategy = strategyMapper.selectById(strategyId);
        if (strategy == null) {
            log.warn("策略不存在，ID: {}", strategyId);
            return false;
        }
        long oldUsage = strategy.getUsageCount() == null ? 0L : strategy.getUsageCount();
        double oldRate = strategy.getSuccessRate() == null ? 0.0 : strategy.getSuccessRate();
        double newRate = ((oldRate * oldUsage) + (successful ? 1.0 : 0.0)) / (oldUsage + 1.0);
        OffsetDateTime now = OffsetDateTime.now();
        UpdateWrapper<IrrigationStrategy> uw = new UpdateWrapper<>();
        uw.eq("id", strategyId)
          .set("success_rate", newRate)
          .set("updated_at", now)
          .setSql("usage_count = COALESCE(usage_count, 0) + 1");
        int r = strategyMapper.update(null, uw);
        return r > 0;
    }

    @Override
    public List<IrrigationStrategy> importStrategies(String configJson) {
        try {
            List<IrrigationStrategy> list = objectMapper.readValue(configJson, new TypeReference<List<IrrigationStrategy>>(){});
            for (IrrigationStrategy s : list) {
                s.setId(null);
                s.setCreatedAt(OffsetDateTime.now());
                s.setUpdatedAt(OffsetDateTime.now());
                if (s.getIsEnabled() == null) s.setIsEnabled(true);
                if (s.getPriority() == null) s.setPriority(5);
                if (s.getUsageCount() == null) s.setUsageCount(0L);
                if (s.getSuccessRate() == null) s.setSuccessRate(0.0);
                strategyMapper.insert(s);
            }
            return list;
        } catch (Exception e) {
            log.error("导入策略失败: {}", e.getMessage(), e);
            return List.of();
        }
    }

    @Override
    public String exportStrategies(List<Long> strategyIds) {
        try {
            List<IrrigationStrategy> list = strategyIds.stream()
                    .map(strategyMapper::selectById)
                    .filter(s -> s != null)
                    .collect(Collectors.toList());
            return objectMapper.writeValueAsString(list);
        } catch (Exception e) {
            log.error("导出策略失败: {}", e.getMessage(), e);
            return "[]";
        }
    }

    @Override
    public IrrigationStrategy getBestStrategyForDevice(String deviceUid, String strategyType) {
        log.info("获取最佳策略 - 设备: {}, 类型: {}", deviceUid, strategyType);
        List<IrrigationStrategy> strategies = getStrategiesByType(strategyType);
        if (strategies == null || strategies.isEmpty()) {
            log.warn("未找到指定类型的策略，返回默认策略");
            return getDefaultStrategy();
        }
        return strategies.get(0);
    }
}