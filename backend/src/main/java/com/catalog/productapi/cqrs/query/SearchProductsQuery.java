package com.catalog.productapi.cqrs.query;

import java.math.BigDecimal;

public record SearchProductsQuery(String name, BigDecimal minPrice, BigDecimal maxPrice) {
}
