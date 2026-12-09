package com.starbank.recommender.controller;

import com.starbank.recommender.dto.DynamicRuleDto;
import com.starbank.recommender.dto.RuleStatsDto;
import com.starbank.recommender.service.RuleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RuleStatsController.class)
class RuleStatsControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private RuleService ruleService;

    @Test
    void statsReturnsWrappedStatsWithZeroForMissingCounters() throws Exception {
        DynamicRuleDto rule = new DynamicRuleDto(
                "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                "Инвест копилка",
                "147dde6c-efd7-4ed4-8f57-63b000351499",
                "Текст",
                List.of());
        when(ruleService.getAll()).thenReturn(List.of(rule));
        // правило не срабатывало — счётчик 0
        when(ruleService.getStats()).thenReturn(List.of());

        mockMvc.perform(get("/rule/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats").isArray())
                .andExpect(jsonPath("$.stats[0].rule_id")
                        .value("3fa85f64-5717-4562-b3fc-2c963f66afa6"))
                .andExpect(jsonPath("$.stats[0].count").value(0));
    }
}