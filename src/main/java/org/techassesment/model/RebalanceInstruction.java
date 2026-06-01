package org.techassesment.model;

import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;

public record RebalanceInstruction(String ticker, BigDecimal sharesToTransact) {

    public RebalanceInstruction {
        if (StringUtils.isBlank(ticker)) {
            throw new IllegalArgumentException("Ticker cannot be null or blank.");
        }

        if (sharesToTransact == null) {
            throw new IllegalArgumentException("Shares to transact cannot be null for: %s.".formatted(ticker));
        }

        if (sharesToTransact.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Shares to transact must be a whole number for: %s.".formatted(ticker));
        }
    }
}
