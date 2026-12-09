package com.starbank.recommender.controller;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.starbank.recommender.dto.DynamicRuleDto;
import com.starbank.recommender.dto.QueryJson;
import com.starbank.recommender.service.RuleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RuleController.class)
class RuleControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockBean
    private RuleService ruleService;

    @Test
    void createRuleReturnsCreatedRule() throws Exception {
        DynamicRuleDto dto = new DynamicRuleDto(
                "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                "Инвест копилка",
                "147dde6c-efd7-4ed4-8f57-63b000351499",
                "Текст",
                List.of(new QueryJson("USER_OF", List.of("DEBIT"), false)));

        mockMvc.perform(post("/rule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk());

        verify(ruleService).create(org.mockito.ArgumentMatchers.any(DynamicRuleDto.class));
    }

    @Test
    void getAllReturnsDataWrapper() throws Exception {
        org.mockito.Mockito.when(ruleService.getAll()).thenReturn(List.of());

        mockMvc.perform(get("/rule"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/rule/147dde6c-efd7-4ed4-8f57-63b000351499"))
                .andExpect(status().isNoContent());

        verify(ruleService).deleteByProductId("147dde6c-efd7-4ed4-8f57-63b000351499");
    }
}