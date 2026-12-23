package com.catalog.productapi.cqrs.command;

import java.math.BigDecimal;

public record CreateProductCommand(String name, String description, BigDecimal price) {
}
