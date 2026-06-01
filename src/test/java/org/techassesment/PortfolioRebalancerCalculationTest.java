package org.techassesment;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.techassesment.model.RebalanceInstruction;
import org.techassesment.model.Security;
import org.techassesment.service.PortfolioRebalancer;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioRebalancerCalculationTest {

    private final PortfolioRebalancer rebalancer = new PortfolioRebalancer();

    @Test
    @DisplayName("Scenario 1: Rebalance a standard mix of buys, sells, and unchanged stocks (sample Account-ABC)")
    void shouldCalculateCorrectMixOfBuysSellsAndHolds() {
        BigDecimal totalAssets = new BigDecimal("100000");
        List<Security> portfolio = List.of(
                new Security("IBM", new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("150")),
                new Security("MSFT", new BigDecimal("20"), new BigDecimal("20"), new BigDecimal("90")),
                new Security("ORCL", new BigDecimal("30"), new BigDecimal("20"), new BigDecimal("220")),
                new Security("AAPL", new BigDecimal("20"), new BigDecimal("20"), new BigDecimal("450")),
                new Security("HD", new BigDecimal("20"), new BigDecimal("20"), new BigDecimal("70")));

        List<RebalanceInstruction> instructions = rebalancer.calculateRebalance(portfolio, totalAssets);

        assertThat(instructions)
                .containsExactlyInAnyOrder(
                        new RebalanceInstruction("IBM", new BigDecimal("66")),
                        new RebalanceInstruction("MSFT", new BigDecimal("0")),
                        new RebalanceInstruction("ORCL", new BigDecimal("-45")),
                        new RebalanceInstruction("AAPL", new BigDecimal("0")),
                        new RebalanceInstruction("HD", new BigDecimal("0")));
    }

    @Test
    @DisplayName("Scenario 2: Return zero shares to transact when portfolio is already balanced")
    void shouldReturnZeroTradesWhenPortfolioIsAlreadyBalanced() {
        BigDecimal totalAssets = new BigDecimal("5000");
        List<Security> portfolio = List.of(
                new Security("SEC1", new BigDecimal("40"), new BigDecimal("40"), new BigDecimal("100")),
                new Security("SEC2", new BigDecimal("60"), new BigDecimal("60"), new BigDecimal("200")));

        List<RebalanceInstruction> instructions = rebalancer.calculateRebalance(portfolio, totalAssets);

        assertThat(instructions)
                .containsExactlyInAnyOrder(
                        new RebalanceInstruction("SEC1", BigDecimal.ZERO),
                        new RebalanceInstruction("SEC2", BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Scenario 3: Completely sell off a security when its target percentage is set to zero")
    void shouldLiquidateStockUsingNearestWholeShareReconstructionWhenTargetPercentageIsSetToZero() {
        BigDecimal totalAssets = new BigDecimal("9999.99");
        List<Security> portfolio = List.of(
                new Security("SEC1", new BigDecimal("100"), new BigDecimal("0"), new BigDecimal("200")),
                new Security("SEC2", new BigDecimal("0"), new BigDecimal("100"), new BigDecimal("100")));

        List<RebalanceInstruction> instructions = rebalancer.calculateRebalance(portfolio, totalAssets);

        assertThat(instructions)
                .containsExactlyInAnyOrder(
                        new RebalanceInstruction("SEC1", new BigDecimal("-50")),
                        new RebalanceInstruction("SEC2", new BigDecimal("99")));
    }

    @Test
    @DisplayName("Scenario 4: Round down share counts to prevent spending more cash than available")
    void shouldRoundDownNumberOfSharesToBuyToAvoidOverspendingCash() {
        BigDecimal totalAssets = new BigDecimal("1999.99");
        List<Security> portfolio =
                List.of(new Security("SEC1", new BigDecimal("0"), new BigDecimal("100"), new BigDecimal("1000.00")));

        List<RebalanceInstruction> instructions = rebalancer.calculateRebalance(portfolio, totalAssets);

        assertThat(instructions).containsExactly(new RebalanceInstruction("SEC1", new BigDecimal("1")));
    }

    @Test
    @DisplayName("Scenario 5: Return zero shares if the stock is more expensive than the whole total asset value")
    void shouldReturnZeroSharesIfTotalAssetSmallerThanSingleSharePrice() {
        BigDecimal totalAssets = new BigDecimal("2500");
        List<Security> portfolio =
                List.of(new Security("SEC1", new BigDecimal("0"), new BigDecimal("100"), new BigDecimal("2500.01")));

        List<RebalanceInstruction> results = rebalancer.calculateRebalance(portfolio, totalAssets);

        assertThat(results).containsExactly(new RebalanceInstruction("SEC1", BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Scenario 6: Handle penny stocks (low unit price)")
    void shouldHandlePennyStocksWhenRebalancingPortfolio() {
        BigDecimal totalAssets = new BigDecimal("10000000");
        List<Security> portfolio = List.of(
                new Security("SEC1", new BigDecimal("0"), new BigDecimal("5"), new BigDecimal("0.01")),
                new Security("SEC2", new BigDecimal("100"), new BigDecimal("95"), new BigDecimal("500")));

        List<RebalanceInstruction> results = rebalancer.calculateRebalance(portfolio, totalAssets);

        assertThat(results)
                .containsExactlyInAnyOrder(
                        new RebalanceInstruction("SEC1", new BigDecimal("50000000")),
                        new RebalanceInstruction("SEC2", new BigDecimal("-1000")));
    }
}
