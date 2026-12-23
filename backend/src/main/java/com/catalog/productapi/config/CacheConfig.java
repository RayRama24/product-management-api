package com.catalog.productapi.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Spring Cache abstraction.
 * Defaults to Caffeine In-Memory Cache (see application.yml) and seamlessly
 * switches to Redis when running with --spring.profiles.active=redis.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String PRODUCTS_ALL_CACHE = "products_all";
    public static final String PRODUCT_BY_ID_CACHE = "product_by_id";
    public static final String PRODUCT_SEARCH_CACHE = "product_search";
}
