package com.financeadvisor.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PercentageCalculator {

    private static final int SCALE = 4;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private PercentageCalculator() {
    }

    public static double percentageOf(BigDecimal part, BigDecimal total) {
        if (part == null || total == null || BigDecimal.ZERO.compareTo(total) == 0) {
            return 0.0;
        }
        return part.divide(total, SCALE, RoundingMode.HALF_UP).multiply(HUNDRED).doubleValue();
    }
}
