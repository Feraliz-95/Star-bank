package com.starbank.recommender.service;

import com.starbank.recommender.dto.QueryJson;
import com.starbank.recommender.repository.RecommendationsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DynamicRuleEvaluatorTest {

    private static final UUID USER_ID =
            UUID.fromString("1fa85f64-5717-4562-b3fc-2c963f66afa6");

    @Mock
    private RecommendationsRepository repository;

    private DynamicRuleEvaluator evaluator;

    @BeforeEach
    void setUp() {
        evaluator = new DynamicRuleEvaluator(repository);
    }

    private QueryJson query(String query, List<String> arguments, boolean negate) {
        return new QueryJson(query, arguments, negate);
    }

    @Test
    @DisplayName("USER_OF: true, если у пользователя есть продукт данного типа")
    void userOfTrueWhenCountPositive() {
        when(repository.countTransactionsByProductType(USER_ID, "DEBIT")).thenReturn(1);

        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("USER_OF", List.of("DEBIT"), false)));

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("USER_OF: false, если транзакций нет")
    void userOfFalseWhenCountZero() {
        when(repository.countTransactionsByProductType(USER_ID, "DEBIT")).thenReturn(0);

        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("USER_OF", List.of("DEBIT"), false)));

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("ACTIVE_USER_OF: true при пяти и более транзакциях")
    void activeUserOfTrueAtFiveTransactions() {
        when(repository.countTransactionsByProductType(USER_ID, "DEBIT")).thenReturn(5);

        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("ACTIVE_USER_OF", List.of("DEBIT"), false)));

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("ACTIVE_USER_OF: false при четырёх транзакциях — порог ровно пять")
    void activeUserOfFalseBelowFive() {
        when(repository.countTransactionsByProductType(USER_ID, "DEBIT")).thenReturn(4);

        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("ACTIVE_USER_OF", List.of("DEBIT"), false)));

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("TRANSACTION_SUM_COMPARE: 100 > 50 — true")
    void sumCompareGreaterTrue() {
        when(repository.sumByTypeAndOperation(USER_ID, "DEBIT", "DEPOSIT")).thenReturn(100);

        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("TRANSACTION_SUM_COMPARE",
                        List.of("DEBIT", "DEPOSIT", ">", "50"), false)));

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("TRANSACTION_SUM_COMPARE: 10 > 50 — false")
    void sumCompareGreaterFalse() {
        when(repository.sumByTypeAndOperation(USER_ID, "DEBIT", "DEPOSIT")).thenReturn(10);

        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("TRANSACTION_SUM_COMPARE",
                        List.of("DEBIT", "DEPOSIT", ">", "50"), false)));

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("TRANSACTION_SUM_COMPARE: операторы =, <, >=, <=")
    void sumCompareAllOperators() {
        when(repository.sumByTypeAndOperation(USER_ID, "DEBIT", "DEPOSIT")).thenReturn(50);

        assertThat(evaluator.evaluate(USER_ID,
                List.of(query("TRANSACTION_SUM_COMPARE", List.of("DEBIT", "DEPOSIT", "=", "50"), false))))
                .isTrue();
        assertThat(evaluator.evaluate(USER_ID,
                List.of(query("TRANSACTION_SUM_COMPARE", List.of("DEBIT", "DEPOSIT", "<", "50"), false))))
                .isFalse();
        assertThat(evaluator.evaluate(USER_ID,
                List.of(query("TRANSACTION_SUM_COMPARE", List.of("DEBIT", "DEPOSIT", ">=", "50"), false))))
                .isTrue();
        assertThat(evaluator.evaluate(USER_ID,
                List.of(query("TRANSACTION_SUM_COMPARE", List.of("DEBIT", "DEPOSIT", "<=", "50"), false))))
                .isTrue();
    }

    @Test
    @DisplayName("TRANSACTION_SUM_COMPARE_DEPOSIT_WITHDRAW: сравнивает депозиты и снятия")
    void depositWithdrawCompare() {
        when(repository.sumByTypeAndOperation(USER_ID, "DEBIT", "DEPOSIT")).thenReturn(500);
        when(repository.sumByTypeAndOperation(USER_ID, "DEBIT", "WITHDRAW")).thenReturn(300);

        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("TRANSACTION_SUM_COMPARE_DEPOSIT_WITHDRAW",
                        List.of("DEBIT", ">"), false)));

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("неизвестный тип запроса даёт false")
    void unknownQueryTypeReturnsFalse() {
        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("SOMETHING_ELSE", List.of("DEBIT"), false)));

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("negate инвертирует результат запроса")
    void negateInvertsQueryResult() {
        when(repository.countTransactionsByProductType(USER_ID, "DEBIT")).thenReturn(1);

        boolean result = evaluator.evaluate(USER_ID,
                List.of(query("USER_OF", List.of("DEBIT"), true)));

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("все запросы правила должны выполняться одновременно (allMatch)")
    void allQueriesMustMatch() {
        when(repository.countTransactionsByProductType(USER_ID, "DEBIT")).thenReturn(1);
        when(repository.countTransactionsByProductType(USER_ID, "INVEST")).thenReturn(0);

        boolean result = evaluator.evaluate(USER_ID, List.of(
                query("USER_OF", List.of("DEBIT"), false),
                query("USER_OF", List.of("INVEST"), false)));

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("правило с negated-запросом срабатывает, когда условие не выполняется")
    void negatedQueryPassesWhenConditionAbsent() {
        when(repository.countTransactionsByProductType(USER_ID, "DEBIT")).thenReturn(1);
        when(repository.countTransactionsByProductType(USER_ID, "CREDIT")).thenReturn(0);

        boolean result = evaluator.evaluate(USER_ID, List.of(
                query("USER_OF", List.of("DEBIT"), false),
                query("USER_OF", List.of("CREDIT"), true)));

        assertThat(result).isTrue();
    }
}