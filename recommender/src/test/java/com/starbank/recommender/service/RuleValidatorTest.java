package com.starbank.recommender.service;
import com.starbank.recommender.dto.QueryJson;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RuleValidatorTest {

    private final RuleValidator validator = new RuleValidator();

    static Stream<QueryJson> validQueries() {
        return Stream.of(
                new QueryJson("USER_OF", List.of("DEBIT"), false),
                new QueryJson("ACTIVE_USER_OF", List.of("INVEST"), false),
                new QueryJson("TRANSACTION_SUM_COMPARE",
                        List.of("DEBIT", "DEPOSIT", ">", "100000"), false),
                new QueryJson("TRANSACTION_SUM_COMPARE_DEPOSIT_WITHDRAW",
                        List.of("SAVING", ">="), true)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validQueries")
    void validQueriesPass(QueryJson q) {
        assertThatCode(() -> validator.validate(q)).doesNotThrowAnyException();
    }

    @Test
    void unknownQueryTypeRejected() {
        QueryJson q = new QueryJson("SOMETHING_ELSE", List.of("DEBIT"), false);
        assertThatThrownBy(() -> validator.validate(q))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Неизвестный тип запроса");
    }

    @Test
    void userOfWithWrongArgCountRejected() {
        QueryJson q = new QueryJson("USER_OF", List.of(), false);
        assertThatThrownBy(() -> validator.validate(q))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("требует 1 аргументов");
    }

    @Test
    void userOfWithInvalidProductRejected() {
        QueryJson q = new QueryJson("USER_OF", List.of("STOCKS"), false);
        assertThatThrownBy(() -> validator.validate(q))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Недопустимое значение");
    }

    @Test
    void transactionSumCompareWithFourArgsRequired() {
        QueryJson q = new QueryJson("TRANSACTION_SUM_COMPARE",
                List.of("DEBIT", "DEPOSIT", ">"), false);
        assertThatThrownBy(() -> validator.validate(q))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("требует 4 аргументов");
    }

    @Test
    void transactionSumCompareNegativeValueRejected() {
        QueryJson q = new QueryJson("TRANSACTION_SUM_COMPARE",
                List.of("DEBIT", "DEPOSIT", ">", "-1"), false);
        assertThatThrownBy(() -> validator.validate(q))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("неотрицательным");
    }

    @Test
    void invalidOperatorRejected() {
        QueryJson q = new QueryJson("TRANSACTION_SUM_COMPARE",
                List.of("DEBIT", "DEPOSIT", "==", "100"), false);
        assertThatThrownBy(() -> validator.validate(q))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Недопустимое значение");
    }

    @Test
    void depositWithdrawCompareWithTwoArgsRequired() {
        QueryJson q = new QueryJson("TRANSACTION_SUM_COMPARE_DEPOSIT_WITHDRAW",
                List.of("CREDIT"), false);
        assertThatThrownBy(() -> validator.validate(q))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("требует 2 аргументов");
    }
}