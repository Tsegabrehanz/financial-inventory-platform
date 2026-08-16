package com.example.finventory.web.dto;

import java.math.BigDecimal;

/**
 * One currency's worth of a summary total. Used instead of a single flat
 * {@code BigDecimal} anywhere this project aggregates money, because
 * summing amounts across different currencies without a real conversion
 * rate produces a meaningless number - see {@code
 * FinancialTransactionRepository}'s Javadoc.
 */
public record CurrencySummaryDto(String currency, BigDecimal income, BigDecimal expense, BigDecimal net) {
}
