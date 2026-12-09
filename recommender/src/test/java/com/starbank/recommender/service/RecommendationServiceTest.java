package com.starbank.recommender.service;


import com.starbank.recommender.dto.DynamicRuleDto;
import com.starbank.recommender.dto.QueryJson;
import com.starbank.recommender.dto.RecommendationDto;
import com.starbank.recommender.dto.UserRecommendationsDto;
import com.starbank.recommender.rules.RecommendationRuleSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    private static final UUID USER_ID =
            UUID.fromString("1fa85f64-5717-4562-b3fc-2c963f66afa6");
    private static final String INVEST_PRODUCT_ID =
            "147dde6c-efd7-4ed4-8f57-63b000351499";

    @Mock
    private RecommendationRuleSet firstRuleSet;
    @Mock
    private RecommendationRuleSet secondRuleSet;
    @Mock
    private RuleService ruleService;
    @Mock
    private DynamicRuleEvaluator evaluator;

    private RecommendationService service;

    @BeforeEach
    void setUp() {
        service = new RecommendationService(
                List.of(firstRuleSet, secondRuleSet), ruleService, evaluator);
    }

    private DynamicRuleDto dynamicRule(String productId, String name) {
        return new DynamicRuleDto(
                UUID.randomUUID().toString(),
                name,
                productId,
                "Текст продукта",
                List.of(new QueryJson("USER_OF", List.of("DEBIT"), false)));
    }

    @Test
    @DisplayName("ни статические, ни динамические правила не сработали — пустой список рекомендаций")
    void noRulesMatchedReturnsEmptyList() {
        when(firstRuleSet.apply(USER_ID)).thenReturn(Optional.empty());
        when(secondRuleSet.apply(USER_ID)).thenReturn(Optional.empty());
        when(ruleService.getAll()).thenReturn(List.of());

        UserRecommendationsDto result = service.getRecommendations(USER_ID);

        assertThat(result.userId()).isEqualTo(USER_ID.toString());
        assertThat(result.recommendations()).isEmpty();
        verifyNoInteractions(evaluator);
    }

    @Test
    @DisplayName("сработавшее статическое правило попадает в ответ")
    void staticRuleRecommendationReturned() {
        RecommendationDto invest = new RecommendationDto(
                INVEST_PRODUCT_ID, "Invest 500", "Текст");
        when(firstRuleSet.apply(USER_ID)).thenReturn(Optional.of(invest));
        when(secondRuleSet.apply(USER_ID)).thenReturn(Optional.empty());
        when(ruleService.getAll()).thenReturn(List.of());

        UserRecommendationsDto result = service.getRecommendations(USER_ID);

        assertThat(result.recommendations()).hasSize(1);
        assertThat(result.recommendations().get(0).id()).isEqualTo(INVEST_PRODUCT_ID);
    }

    @Test
    @DisplayName("сработавшее динамическое правило попадает в ответ и увеличивает счётчик")
    void dynamicRuleRecommendationReturnedAndCounterIncremented() {
        when(firstRuleSet.apply(USER_ID)).thenReturn(Optional.empty());
        when(secondRuleSet.apply(USER_ID)).thenReturn(Optional.empty());
        DynamicRuleDto rule = dynamicRule(INVEST_PRODUCT_ID, "Инвест копилка");
        when(ruleService.getAll()).thenReturn(List.of(rule));
        when(evaluator.evaluate(USER_ID, rule.rule())).thenReturn(true);

        UserRecommendationsDto result = service.getRecommendations(USER_ID);

        assertThat(result.recommendations()).hasSize(1);
        assertThat(result.recommendations().get(0).name()).isEqualTo("Инвест копилка");
        verify(ruleService).incrementCounter(rule.id());
    }

    @Test
    @DisplayName("несработавшее динамическое правило не увеличивает счётчик")
    void unmatchedDynamicRuleDoesNotIncrementCounter() {
        when(firstRuleSet.apply(USER_ID)).thenReturn(Optional.empty());
        when(secondRuleSet.apply(USER_ID)).thenReturn(Optional.empty());
        DynamicRuleDto rule = dynamicRule(INVEST_PRODUCT_ID, "Инвест копилка");
        when(ruleService.getAll()).thenReturn(List.of(rule));
        when(evaluator.evaluate(USER_ID, rule.rule())).thenReturn(false);

        UserRecommendationsDto result = service.getRecommendations(USER_ID);

        assertThat(result.recommendations()).isEmpty();
        verify(ruleService, never()).incrementCounter(any());
    }

    @Test
    @DisplayName("динамическое правило не дублирует продукт, уже выданный статическим, но счётчик инкрементирует")
    void dynamicRuleDoesNotDuplicateExistingProduct() {
        RecommendationDto invest = new RecommendationDto(
                INVEST_PRODUCT_ID, "Invest 500", "Текст");
        when(firstRuleSet.apply(USER_ID)).thenReturn(Optional.of(invest));
        when(secondRuleSet.apply(USER_ID)).thenReturn(Optional.empty());
        DynamicRuleDto rule = dynamicRule(INVEST_PRODUCT_ID, "Инвест копилка");
        when(ruleService.getAll()).thenReturn(List.of(rule));
        when(evaluator.evaluate(USER_ID, rule.rule())).thenReturn(true);

        UserRecommendationsDto result = service.getRecommendations(USER_ID);

        assertThat(result.recommendations()).hasSize(1);
        assertThat(result.recommendations().get(0).name()).isEqualTo("Invest 500");
        verify(ruleService).incrementCounter(rule.id());
    }

    @Test
    @DisplayName("оба статических правила сработали — обе рекомендации в ответе")
    void bothStaticRulesReturned() {
        RecommendationDto invest = new RecommendationDto(
                INVEST_PRODUCT_ID, "Invest 500", "Текст");
        RecommendationDto topSaving = new RecommendationDto(
                "59efc544-37a2-4a1a-a390-f73eb028e8de", "Top Saving", "Текст");
        when(firstRuleSet.apply(USER_ID)).thenReturn(Optional.of(invest));
        when(secondRuleSet.apply(USER_ID)).thenReturn(Optional.of(topSaving));
        when(ruleService.getAll()).thenReturn(List.of());

        UserRecommendationsDto result = service.getRecommendations(USER_ID);

        assertThat(result.recommendations()).hasSize(2)
                .extracting(RecommendationDto::name)
                .containsExactly("Invest 500", "Top Saving");
    }
}