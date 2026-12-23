package com.catalog.productapi.cqrs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.catalog.productapi.cqrs.cache.ProductCacheStore;
import com.catalog.productapi.cqrs.command.CreateProductCommand;
import com.catalog.productapi.cqrs.command.DeleteProductCommand;
import com.catalog.productapi.cqrs.command.ProductCommandHandler;
import com.catalog.productapi.cqrs.command.UpdateProductCommand;
import com.catalog.productapi.dto.product.ProductResponse;
import com.catalog.productapi.entity.Product;
import com.catalog.productapi.exception.ResourceNotFoundException;
import com.catalog.productapi.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.Date;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductCommandHandlerTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductCacheStore productCacheStore;

    @InjectMocks
    private ProductCommandHandler handler;

    private Product createEntity(int id, String name, String desc, BigDecimal price) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setDescription(desc);
        p.setPrice(price);
        p.setCreatedAt(new Date());
        return p;
    }

    @Test
    void createProduct_savesAndEvictsCache() {
        Product saved = createEntity(1, "Desk", "Standing desk", new BigDecimal("250.00"));
        when(productRepository.save(any(Product.class))).thenReturn(saved);

        ProductResponse res = handler.handle(
                new CreateProductCommand("  Desk  ", " Standing desk ", new BigDecimal("250.00"))
        ).join();

        assertEquals(1, res.getId());
        assertEquals("Desk", res.getName());
        assertNotNull(res.getCreatedAt());
        verify(productCacheStore).evictAllProductCaches();
    }

    @Test
    void updateProduct_updatesAndEvictsCache() {
        Product existing = createEntity(1, "Desk", "Old", new BigDecimal("200.00"));
        when(productRepository.findById(1)).thenReturn(Optional.of(existing));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductResponse res = handler.handle(
                new UpdateProductCommand(1, "Desk Pro", "Upgraded", new BigDecimal("350.00"))
        ).join();

        assertEquals("Desk Pro", res.getName());
        assertEquals(new BigDecimal("350.00"), res.getPrice());
        verify(productCacheStore).evictAllProductCaches();
    }

    @Test
    void updateProduct_whenNotFound_throwsException() {
        when(productRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                handler.handle(new UpdateProductCommand(99, "X", "Y", new BigDecimal("10.00"))));
    }

    @Test
    void deleteProduct_deletesAndEvictsCache() {
        Product existing = createEntity(1, "Desk", "Old", new BigDecimal("200.00"));
        when(productRepository.findById(1)).thenReturn(Optional.of(existing));

        handler.handle(new DeleteProductCommand(1)).join();

        verify(productRepository).delete(existing);
        verify(productCacheStore).evictAllProductCaches();
    }

    @Test
    void deleteProduct_whenNotFound_throwsException() {
        when(productRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                handler.handle(new DeleteProductCommand(99)));
    }
}
