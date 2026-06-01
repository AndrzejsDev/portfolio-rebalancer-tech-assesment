package org.techassesment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.techassesment.model.Security;
import org.techassesment.service.PortfolioRebalancer;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PortfolioRebalancerValidationTest {

    private final PortfolioRebalancer rebalancer = new PortfolioRebalancer();

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-0.01", "999.99"})
    @DisplayName("Scenario 7: Reject calculations when total asset value smaller than minimum")
    void shouldThrowErrorForInvalidTotalAssetValue(String totalAssetValue) {
        BigDecimal invalidTotalAssets = new BigDecimal(totalAssetValue);
        List<Security> validPortfolio =
                List.of(new Security("SEC1", new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("1")));

        assertThatThrownBy(() -> rebalancer.calculateRebalance(validPortfolio, invalidTotalAssets))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Total asset value must be greater than or equal to");
    }

    @ParameterizedTest
    @CsvSource({"50, 49.99", "50, 50.01"})
    @DisplayName("Scenario 8: Reject calculations if desired target percentages do not total 100%")
    void shouldThrowErrorWhenTargetPercentagesDoNotSumToOneHundred(
            String security1TargetPercentage, String security2TargetPercentage) {
        BigDecimal validTotalAssets = new BigDecimal("100000");
        List<Security> invalidPortfolio = List.of(
                new Security(
                        "SEC1", new BigDecimal("0"), new BigDecimal(security1TargetPercentage), new BigDecimal("1")),
                new Security(
                        "SEC2", new BigDecimal("0"), new BigDecimal(security2TargetPercentage), new BigDecimal("2")));

        assertThatThrownBy(() -> rebalancer.calculateRebalance(invalidPortfolio, validTotalAssets))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Total target percentages must be exactly 100");
    }

    @Test
    @DisplayName("Scenario 9: Empty portfolio (list of securities) should be rejected")
    void shouldRejectEmptyPortfolio() {
        BigDecimal totalAssets = new BigDecimal("10000");
        List<Security> emptyPortfolio = List.of();

        assertThatThrownBy(() -> rebalancer.calculateRebalance(emptyPortfolio, totalAssets))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cannot be empty");
    }

    @ParameterizedTest(name = "Scenario 10: Reject creation of invalid security - {1}")
    @MethodSource("invalidSecurityDataProvider")
    void shouldThrowErrorWhenConstructingInvalidSecurity(
            Security.SecurityBuilder securityBuilder, String expectedMessage) {
        assertThatThrownBy(securityBuilder::build)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(expectedMessage);
    }

    private static Stream<Arguments> invalidSecurityDataProvider() {
        return Stream.of(
                Arguments.of(
                        aValidSecurity().currentWeight(new BigDecimal("-0.01")),
                        "Current weight percentage must be between 0 and 100"),
                Arguments.of(
                        aValidSecurity().currentWeight(new BigDecimal("100.01")),
                        "Current weight percentage must be between 0 and 100"),
                Arguments.of(
                        aValidSecurity().targetWeight(new BigDecimal("-0.01")),
                        "Target weight percentage must be between 0 and 100"),
                Arguments.of(
                        aValidSecurity().targetWeight(new BigDecimal("100.01")),
                        "Target weight percentage must be between 0 and 100"),
                Arguments.of(aValidSecurity().unitPrice(new BigDecimal("0.00")), "Unit price must be greater than 0"),
                Arguments.of(aValidSecurity().unitPrice(new BigDecimal("-0.01")), "Unit price must be greater than 0"));
    }

    private static Security.SecurityBuilder aValidSecurity() {
        return new Security("SEC1", new BigDecimal("0"), new BigDecimal("100"), new BigDecimal("150.00")).toBuilder();
    }
}
