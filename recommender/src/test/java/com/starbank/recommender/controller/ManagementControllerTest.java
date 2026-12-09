package com.starbank.recommender.controller;


import com.github.benmanes.caffeine.cache.Cache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Properties;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ManagementController.class)
class ManagementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean(name = "userOfCache")
    private Cache<String, Integer> userOfCache;

    @MockBean(name = "sumByTypeCache")
    private Cache<String, Integer> sumByTypeCache;

    @MockBean
    private ObjectProvider<BuildProperties> buildProperties;

    @BeforeEach
    void setUp() {
        Properties props = new Properties();
        props.setProperty("name", "recommender");
        props.setProperty("version", "1.0.0");
        when(buildProperties.getObject()).thenReturn(new BuildProperties(props));
    }

    @Test
    void clearCachesInvalidatesBothCaches() throws Exception {
        mockMvc.perform(post("/management/clear-caches"))
                .andExpect(status().isOk());

        verify(userOfCache).invalidateAll();
        verify(sumByTypeCache).invalidateAll();
    }

    @Test
    void infoReturnsNameAndVersion() throws Exception {
        mockMvc.perform(get("/management/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("recommender"))
                .andExpect(jsonPath("$.version").exists());
    }
}