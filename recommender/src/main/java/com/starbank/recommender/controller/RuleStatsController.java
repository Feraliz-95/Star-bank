package com.starbank.recommender.controller;
import com.starbank.recommender.dto.DynamicRuleDto;
import com.starbank.recommender.dto.RuleStatsDto;
import com.starbank.recommender.service.RuleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/rule")
public class RuleStatsController {

    private final RuleService ruleService;

    public RuleStatsController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping("/stats")
    public Map<String, List<RuleStatsDto>> getStats() {
        // 1. Статистика срабатываний: id правила -> счётчик
        Map<String, Long> counts = ruleService.getStats().stream()
                .collect(Collectors.toMap(RuleStatsDto::rule_id, RuleStatsDto::count));

        // 2. Все правила; у кого нет записи в статистике — счётчик 0
        List<RuleStatsDto> stats = ruleService.getAll().stream()
                .map(r -> new RuleStatsDto(r.id(), counts.getOrDefault(r.id(), 0L)))
                .toList();

        // 3. Оборачиваем в "stats", как требует ТЗ
        return Map.of("stats", stats);
    }
}