package com.catalog.productapi.cqrs.query;

import com.catalog.productapi.config.AsyncConfig;
import com.catalog.productapi.cqrs.cache.ProductCacheStore;
import com.catalog.productapi.dto.product.ProductResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * CQRS Query Handler for asynchronous read and search operations on Products.
 * Delegates to ProductCacheStore so frequently accessed queries are served from cache.
 */
@Service
public class ProductQueryHandler {

    private static final Logger log = LogManager.getLogger(ProductQueryHandler.class);

    private final ProductCacheStore productCacheStore;

    public ProductQueryHandler(ProductCacheStore productCacheStore) {
        this.productCacheStore = productCacheStore;
    }

    @Async(AsyncConfig.ASYNC_EXECUTOR)
    public CompletableFuture<List<ProductResponse>> handle(GetAllProductsQuery query) {
        log.info("Handling GetAllProductsQuery on thread={}", Thread.currentThread().getName());
        return CompletableFuture.completedFuture(productCacheStore.findAll());
    }

    @Async(AsyncConfig.ASYNC_EXECUTOR)
    public CompletableFuture<ProductResponse> handle(GetProductByIdQuery query) {
        log.info("Handling GetProductByIdQuery id={} on thread={}", query.id(), Thread.currentThread().getName());
        return CompletableFuture.completedFuture(productCacheStore.findById(query.id()));
    }

    @Async(AsyncConfig.ASYNC_EXECUTOR)
    public CompletableFuture<List<ProductResponse>> handle(SearchProductsQuery query) {
        log.info("Handling SearchProductsQuery name='{}', minPrice={}, maxPrice={} on thread={}",
                query.name(), query.minPrice(), query.maxPrice(), Thread.currentThread().getName());

        if (query.minPrice() != null && query.maxPrice() != null
                && query.minPrice().compareTo(query.maxPrice()) > 0) {
            throw new IllegalArgumentException("minPrice must be less than or equal to maxPrice");
        }

        return CompletableFuture.completedFuture(
                productCacheStore.search(query.name(), query.minPrice(), query.maxPrice())
        );
    }
}
