package com.catalog.productapi.cqrs.command;

import com.catalog.productapi.config.AsyncConfig;
import com.catalog.productapi.cqrs.cache.ProductCacheStore;
import com.catalog.productapi.dto.product.ProductResponse;
import com.catalog.productapi.entity.Product;
import com.catalog.productapi.exception.ResourceNotFoundException;
import com.catalog.productapi.repository.ProductRepository;
import java.util.Date;
import java.util.concurrent.CompletableFuture;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CQRS Command Handler responsible for all asynchronous write operations on Products.
 * Invalidates product caches after every mutation to maintain consistency.
 */
@Service
public class ProductCommandHandler {

    private static final Logger log = LogManager.getLogger(ProductCommandHandler.class);

    private final ProductRepository productRepository;
    private final ProductCacheStore productCacheStore;

    public ProductCommandHandler(ProductRepository productRepository, ProductCacheStore productCacheStore) {
        this.productRepository = productRepository;
        this.productCacheStore = productCacheStore;
    }

    @Async(AsyncConfig.ASYNC_EXECUTOR)
    @Transactional
    public CompletableFuture<ProductResponse> handle(CreateProductCommand command) {
        log.info("Handling CreateProductCommand for name='{}' on thread={}",
                command.name(), Thread.currentThread().getName());

        Product product = new Product();
        product.setName(command.name().trim());
        product.setDescription(command.description() != null ? command.description().trim() : null);
        product.setPrice(command.price());
        product.setCreatedAt(new Date());

        Product saved = productRepository.save(product);
        productCacheStore.evictAllProductCaches();

        log.info("Created product id={} name='{}'", saved.getId(), saved.getName());
        return CompletableFuture.completedFuture(ProductResponse.fromEntity(saved));
    }

    @Async(AsyncConfig.ASYNC_EXECUTOR)
    @Transactional
    public CompletableFuture<ProductResponse> handle(UpdateProductCommand command) {
        log.info("Handling UpdateProductCommand for id={} on thread={}",
                command.id(), Thread.currentThread().getName());

        Product existing = productRepository.findById(command.id())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + command.id()));

        existing.setName(command.name().trim());
        existing.setDescription(command.description() != null ? command.description().trim() : null);
        existing.setPrice(command.price());

        Product updated = productRepository.save(existing);
        productCacheStore.evictAllProductCaches();

        log.info("Updated product id={} name='{}'", updated.getId(), updated.getName());
        return CompletableFuture.completedFuture(ProductResponse.fromEntity(updated));
    }

    @Async(AsyncConfig.ASYNC_EXECUTOR)
    @Transactional
    public CompletableFuture<Void> handle(DeleteProductCommand command) {
        log.info("Handling DeleteProductCommand for id={} on thread={}",
                command.id(), Thread.currentThread().getName());

        Product existing = productRepository.findById(command.id())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + command.id()));

        productRepository.delete(existing);
        productCacheStore.evictAllProductCaches();

        log.info("Deleted product id={}", command.id());
        return CompletableFuture.completedFuture(null);
    }
}
