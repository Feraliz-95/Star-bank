package com.starbank.recommender.controller;

import com.starbank.recommender.dto.RecommendationDto;
import com.starbank.recommender.dto.UserRecommendationsDto;
import com.starbank.recommender.service.RecommendationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecommendationController.class)
class RecommendationControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private RecommendationService service;

    private static final UUID USER_ID =
            UUID.fromString("1fa85f64-5717-4562-b3fc-2c963f66afa6");

    @Test
    void returnsRecommendationsForUser() throws Exception {
        when(service.getRecommendations(USER_ID))
                .thenReturn(new UserRecommendationsDto(
                        USER_ID.toString(),
                        List.of(new RecommendationDto(
                                "147dde6c-efd7-4ed4-8f57-63b000351499",
                                "Инвест копилка",
                                "Текст"))));

        mockMvc.perform(get("/recommendation/" + USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user_id").value(USER_ID.toString()))
                .andExpect(jsonPath("$.recommendations[0].name").value("Инвест копилка"));
    }

    @Test
    void invalidUserIdReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/recommendation/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }
}