package com.catalog.productapi.controller;

import com.catalog.productapi.cqrs.command.CreateProductCommand;
import com.catalog.productapi.cqrs.command.DeleteProductCommand;
import com.catalog.productapi.cqrs.command.ProductCommandHandler;
import com.catalog.productapi.cqrs.command.UpdateProductCommand;
import com.catalog.productapi.cqrs.query.GetAllProductsQuery;
import com.catalog.productapi.cqrs.query.GetProductByIdQuery;
import com.catalog.productapi.cqrs.query.ProductQueryHandler;
import com.catalog.productapi.cqrs.query.SearchProductsQuery;
import com.catalog.productapi.dto.ApiResponse;
import com.catalog.productapi.dto.product.ProductRequest;
import com.catalog.productapi.dto.product.ProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller for Product CRUD and Search endpoints.
 * Follows CQRS by delegating reads to ProductQueryHandler and writes to ProductCommandHandler.
 */
@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product CRUD and search endpoints")
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private final ProductQueryHandler productQueryHandler;
    private final ProductCommandHandler productCommandHandler;

    public ProductController(
            ProductQueryHandler productQueryHandler,
            ProductCommandHandler productCommandHandler) {
        this.productQueryHandler = productQueryHandler;
        this.productCommandHandler = productCommandHandler;
    }

    @GetMapping
    @Operation(summary = "Retrieve all products")
    public CompletableFuture<ResponseEntity<ApiResponse<List<ProductResponse>>>> getAllProducts() {
        return productQueryHandler.handle(new GetAllProductsQuery())
                .thenApply(products -> ResponseEntity.ok(
                        ApiResponse.ok("Products retrieved successfully", products)));
    }

    @GetMapping("/search")
    @Operation(summary = "Search and filter products by name and/or price range")
    public CompletableFuture<ResponseEntity<ApiResponse<List<ProductResponse>>>> searchProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        return productQueryHandler.handle(new SearchProductsQuery(name, minPrice, maxPrice))
                .thenApply(products -> ResponseEntity.ok(
                        ApiResponse.ok("Products search completed successfully", products)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve a single product by ID")
    public CompletableFuture<ResponseEntity<ApiResponse<ProductResponse>>> getProductById(
            @PathVariable int id) {
        return productQueryHandler.handle(new GetProductByIdQuery(id))
                .thenApply(product -> ResponseEntity.ok(
                        ApiResponse.ok("Product retrieved successfully", product)));
    }

    @PostMapping
    @Operation(summary = "Create a new product")
    public CompletableFuture<ResponseEntity<ApiResponse<ProductResponse>>> createProduct(
            @Valid @RequestBody ProductRequest request) {
        CreateProductCommand command = new CreateProductCommand(
                request.getName(),
                request.getDescription(),
                request.getPrice());
        return productCommandHandler.handle(command)
                .thenApply(created -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(ApiResponse.ok("Product created successfully", created)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing product by ID")
    public CompletableFuture<ResponseEntity<ApiResponse<ProductResponse>>> updateProduct(
            @PathVariable int id,
            @Valid @RequestBody ProductRequest request) {
        UpdateProductCommand command = new UpdateProductCommand(
                id,
                request.getName(),
                request.getDescription(),
                request.getPrice());
        return productCommandHandler.handle(command)
                .thenApply(updated -> ResponseEntity.ok(
                        ApiResponse.ok("Product updated successfully", updated)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product by ID")
    public CompletableFuture<ResponseEntity<ApiResponse<Void>>> deleteProduct(@PathVariable int id) {
        return productCommandHandler.handle(new DeleteProductCommand(id))
                .thenApply(ignored -> ResponseEntity.ok(
                        ApiResponse.ok("Product deleted successfully", null)));
    }
}
