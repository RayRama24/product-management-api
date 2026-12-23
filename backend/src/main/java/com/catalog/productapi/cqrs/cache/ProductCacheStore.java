package com.catalog.productapi.cqrs.cache;

import com.catalog.productapi.config.CacheConfig;
import com.catalog.productapi.dto.product.ProductResponse;
import com.catalog.productapi.entity.Product;
import com.catalog.productapi.exception.ResourceNotFoundException;
import com.catalog.productapi.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dedicated caching boundary for frequently accessed read endpoints.
 * Kept synchronous and invoked by async CQRS handlers so Spring Cache AOP
 * works seamlessly across both Caffeine (in-memory) and Redis backends.
 */
@Component
public class ProductCacheStore {

    private static final Logger log = LogManager.getLogger(ProductCacheStore.class);

    private final ProductRepository productRepository;

    public ProductCacheStore(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.PRODUCTS_ALL_CACHE, key = "'all'")
    public List<ProductResponse> findAll() {
        log.info("Cache miss for '{}': loading all products from database", CacheConfig.PRODUCTS_ALL_CACHE);
        return productRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(ProductResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.PRODUCT_BY_ID_CACHE, key = "#id")
    public ProductResponse findById(int id) {
        log.info("Cache miss for '{}' id={}: loading product from database", CacheConfig.PRODUCT_BY_ID_CACHE, id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return ProductResponse.fromEntity(product);
    }

    @Transactional(readOnly = true)
    @Cacheable(
            value = CacheConfig.PRODUCT_SEARCH_CACHE,
            key = "(#name == null ? '' : #name.trim().toLowerCase()) + ':' + (#minPrice == null ? '' : #minPrice.toPlainString()) + ':' + (#maxPrice == null ? '' : #maxPrice.toPlainString())"
    )
    public List<ProductResponse> search(String name, BigDecimal minPrice, BigDecimal maxPrice) {
        log.info("Cache miss for '{}': querying database name='{}', minPrice={}, maxPrice={}",
                CacheConfig.PRODUCT_SEARCH_CACHE, name, minPrice, maxPrice);
        Specification<Product> spec = Specification
                .where(ProductRepository.nameContains(name))
                .and(ProductRepository.priceGreaterThanOrEqual(minPrice))
                .and(ProductRepository.priceLessThanOrEqual(maxPrice));

        return productRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(ProductResponse::fromEntity)
                .toList();
    }

    @Caching(evict = {
            @CacheEvict(value = CacheConfig.PRODUCTS_ALL_CACHE, allEntries = true),
            @CacheEvict(value = CacheConfig.PRODUCT_BY_ID_CACHE, allEntries = true),
            @CacheEvict(value = CacheConfig.PRODUCT_SEARCH_CACHE, allEntries = true)
    })
    public void evictAllProductCaches() {
        log.info("Evicted all product caches after write operation");
    }
}
