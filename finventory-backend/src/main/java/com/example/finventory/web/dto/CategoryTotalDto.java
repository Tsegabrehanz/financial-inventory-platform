package com.example.finventory.web.dto;

import java.math.BigDecimal;

/** One row of the "spend/income by category" breakdown, over the trailing 30-day window, scoped to one currency. */
public record CategoryTotalDto(String category, String type, String currency, BigDecimal total) {
}
