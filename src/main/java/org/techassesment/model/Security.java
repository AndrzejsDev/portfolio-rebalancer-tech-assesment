package org.techassesment.model;

import lombok.Builder;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;

@Builder(toBuilder = true)
public record Security(String ticker, BigDecimal currentWeight, BigDecimal targetWeight, BigDecimal unitPrice) {

    public Security {
        if (StringUtils.isBlank(ticker)) {
            throw new IllegalArgumentException("Ticker cannot be null or blank.");
        }
        if (currentWeight == null) {
            throw new IllegalArgumentException("Current weight cannot be null.");
        }
        if (targetWeight == null) {
            throw new IllegalArgumentException("Target weight cannot be null.");
        }
        if (unitPrice == null) {
            throw new IllegalArgumentException("Unit price cannot be null.");
        }

        final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");

        if (currentWeight.compareTo(BigDecimal.ZERO) < 0 || currentWeight.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalArgumentException(
                    "Current weight percentage must be between 0 and 100 for: %s.".formatted(ticker));
        }
        if (targetWeight.compareTo(BigDecimal.ZERO) < 0 || targetWeight.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalArgumentException(
                    "Target weight percentage must be between 0 and 100 for: %s.".formatted(ticker));
        }

        if (unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Unit price must be greater than 0 for: %s.".formatted(ticker));
        }
    }
}
