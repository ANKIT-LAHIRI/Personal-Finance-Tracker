package com.ankit.finance.dto;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Totals for one month (period = "2025-11") or for all time (period = "all").
 * expenseByCategory is ordered from the largest spend to the smallest.
 */
public record SummaryResponse(
        String period,
        BigDecimal totalIncome,
        BigDecimal totalExpense,
        BigDecimal balance,
        int transactionCount,
        Map<String, BigDecimal> expenseByCategory) {
}
