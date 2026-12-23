package com.catalog.productapi.cqrs.command;

import java.math.BigDecimal;

public record UpdateProductCommand(int id, String name, String description, BigDecimal price) {
}
