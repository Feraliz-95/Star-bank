package com.starbank.recommender.service;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.starbank.recommender.dto.DynamicRuleDto;
import com.starbank.recommender.dto.QueryJson;
import com.starbank.recommender.dto.RuleStatsDto;
import com.starbank.recommender.entity.DynamicRule;
import com.starbank.recommender.repository.rules.DynamicRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RuleServiceTest {

    @Mock
    private DynamicRuleRepository repository;
    @Mock
    private RuleValidator validator;

    private RuleService service;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        service = new RuleService(repository, objectMapper, validator);
    }

    private DynamicRuleDto dto() {
        return new DynamicRuleDto(
                UUID.randomUUID().toString(),
                "Инвест копилка",
                "147dde6c-efd7-4ed4-8f57-63b000351499",
                "Текст продукта",
                List.of(new QueryJson("USER_OF", List.of("DEBIT"), false)));
    }

    @Test
    @DisplayName("create сериализует правило и сохраняет сущность в репозиторий")
    void createSavesEntityWithSerializedRule() throws Exception {
        DynamicRuleDto input = dto();

        DynamicRule saved = new DynamicRule();
        UUID generatedId = UUID.randomUUID();
        ReflectionTestUtils.setField(saved, "id", generatedId);
        saved.setProductName(input.productName());
        saved.setProductId(input.productId());
        saved.setProductText(input.productText());
        saved.setRuleJson(objectMapper.writeValueAsString(input.rule()));
        when(repository.save(any(DynamicRule.class))).thenReturn(saved);

        DynamicRuleDto result = service.create(input);

        ArgumentCaptor<DynamicRule> captor = ArgumentCaptor.forClass(DynamicRule.class);
        verify(repository).save(captor.capture());
        DynamicRule entity = captor.getValue();

        assertThat(entity.getRuleJson())
                .contains("USER_OF")
                .contains("DEBIT");
        assertThat(result.id()).isEqualTo(generatedId.toString());
        assertThat(result.productId()).isEqualTo(input.productId());
    }

    @Test
    @DisplayName("create вызывает валидатор для каждого запроса правила")
    void createCallsValidatorForEachQuery() {
        DynamicRuleDto input = dto();

        when(repository.save(any(DynamicRule.class))).thenAnswer(invocation -> {
            DynamicRule entity = invocation.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
            return entity;
        });

        service.create(input);

        input.rule().forEach(q -> verify(validator).validate(q));
    }

    @Test
    @DisplayName("getAll маппит сущности в DTO с разбором ruleJson")
    void getAllMapsEntitiesToDtos() {
        DynamicRule entity = new DynamicRule();
        ReflectionTestUtils.setField(entity, "id", UUID.randomUUID());
        entity.setProductName("Test");
        entity.setProductId("p-1");
        entity.setProductText("Text");
        entity.setRuleJson("[{\"query\":\"USER_OF\",\"arguments\":[\"DEBIT\"],\"negate\":false}]");
        when(repository.findAll()).thenReturn(List.of(entity));

        List<DynamicRuleDto> result = service.getAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).productId()).isEqualTo("p-1");
        assertThat(result.get(0).rule()).extracting(QueryJson::query)
                .containsExactly("USER_OF");
    }

    @Test
    @DisplayName("getStats маппит строки репозитория в DTO")
    void getStatsMapsRowsToDtos() {
        UUID id = UUID.randomUUID();
        when(repository.findAllIdAndCounter())
                .thenReturn(List.<Object[]>of(new Object[]{id, 7L}));

        List<RuleStatsDto> result = service.getStats();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).rule_id()).isEqualTo(id.toString());
        assertThat(result.get(0).count()).isEqualTo(7L);
    }

    @Test
    @DisplayName("deleteByProductId делегирует вызов репозиторию")
    void deleteByProductIdDelegatesToRepository() {
        service.deleteByProductId("p-1");

        verify(repository).deleteByProductId("p-1");
    }
}