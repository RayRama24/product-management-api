package com.catalog.productapi.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.task.DelegatingSecurityContextAsyncTaskExecutor;

/**
 * Configures a dedicated thread pool for asynchronous database operations and
 * data processing (@Async + CompletableFuture), propagating SecurityContext
 * across async worker threads.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String ASYNC_EXECUTOR = "productAsyncExecutor";

    @Bean(name = ASYNC_EXECUTOR)
    public Executor productAsyncExecutor() {
        ThreadPoolTaskExecutor delegate = new ThreadPoolTaskExecutor();
        delegate.setCorePoolSize(4);
        delegate.setMaxPoolSize(16);
        delegate.setQueueCapacity(100);
        delegate.setThreadNamePrefix("product-async-");
        delegate.initialize();
        return new DelegatingSecurityContextAsyncTaskExecutor(delegate);
    }
}
