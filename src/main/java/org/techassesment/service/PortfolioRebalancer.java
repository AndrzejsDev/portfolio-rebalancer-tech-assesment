package org.techassesment.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.techassesment.model.RebalanceInstruction;
import org.techassesment.model.Security;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public class PortfolioRebalancer {

    private static final Logger logger = LoggerFactory.getLogger(PortfolioRebalancer.class);
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal MINIMUM_ACCOUNT_VALUE = new BigDecimal("1000.00");

    public List<RebalanceInstruction> calculateRebalance(List<Security> portfolio, BigDecimal totalAssets) {
        validateTotalAssets(totalAssets);
        validateSecurityListNotNullNotEmpty(portfolio);

        List<RebalanceInstruction> instructions = new ArrayList<>();
        BigDecimal totalTargetPercentage = BigDecimal.ZERO;

        for (Security security : portfolio) {
            BigDecimal normalizedUnitPrice = security.unitPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal normalizedCurrentPercent = security.currentWeight().setScale(2, RoundingMode.HALF_UP);
            BigDecimal normalizedTargetPercent = security.targetWeight().setScale(2, RoundingMode.HALF_UP);

            totalTargetPercentage = totalTargetPercentage.add(normalizedTargetPercent);

            BigDecimal currentCashFraction = normalizedCurrentPercent.divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP);
            BigDecimal estimatedCurrentCash = totalAssets.multiply(currentCashFraction);
            // estimatedCurrentShares for cases when targetWeight is exactly 0%, and we want to sell exactly all shares
            BigDecimal estimatedCurrentShares =
                    estimatedCurrentCash.divide(normalizedUnitPrice, 0, RoundingMode.HALF_UP);

            if (normalizedTargetPercent.compareTo(BigDecimal.ZERO) == 0) {
                BigDecimal sharesToSell = estimatedCurrentShares.negate();
                instructions.add(new RebalanceInstruction(security.ticker(), sharesToSell));
                continue;
            }

            BigDecimal targetVariance = normalizedTargetPercent.subtract(normalizedCurrentPercent);
            logger.debug("{} - targetVariance: {}", security.ticker(), targetVariance);
            if (targetVariance.compareTo(BigDecimal.ZERO) == 0) {
                instructions.add(new RebalanceInstruction(security.ticker(), BigDecimal.ZERO));
                continue;
            }

            BigDecimal targetVarianceAsFraction = targetVariance.divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP);
            BigDecimal cashToSpendOrReceive = totalAssets.multiply(targetVarianceAsFraction);

            BigDecimal exactSharesAmount = cashToSpendOrReceive.divide(normalizedUnitPrice, 4, RoundingMode.DOWN);
            logger.debug("{} - exactSharesAmount: {}", security.ticker(), exactSharesAmount);
            BigDecimal wholeSharesAmount = exactSharesAmount.setScale(0, RoundingMode.DOWN);
            logger.debug("{} - wholeSharesAmount: {}", security.ticker(), wholeSharesAmount);

            instructions.add(new RebalanceInstruction(security.ticker(), wholeSharesAmount));
        }

        validateTotalTargetPercentage(totalTargetPercentage);

        return instructions;
    }

    private void validateTotalAssets(BigDecimal totalAssets) {
        if (totalAssets == null || totalAssets.compareTo(MINIMUM_ACCOUNT_VALUE) < 0) {
            throw new IllegalArgumentException(
                    "Total asset value must be greater than or equal to %s.".formatted(MINIMUM_ACCOUNT_VALUE));
        }
    }

    private void validateSecurityListNotNullNotEmpty(List<Security> portfolio) {
        if (portfolio == null || portfolio.isEmpty()) {
            throw new IllegalArgumentException("The list of securities cannot be empty.");
        }
    }

    private void validateTotalTargetPercentage(BigDecimal actualTotalTargetPercentage) {
        if (actualTotalTargetPercentage.compareTo(ONE_HUNDRED) != 0) {
            throw new IllegalArgumentException(
                    "Total target percentages must be exactly 100. Current total target percentages: %s."
                            .formatted(actualTotalTargetPercentage));
        }
    }
}
