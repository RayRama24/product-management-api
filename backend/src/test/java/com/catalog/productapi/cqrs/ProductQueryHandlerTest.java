package com.catalog.productapi.cqrs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.catalog.productapi.cqrs.cache.ProductCacheStore;
import com.catalog.productapi.cqrs.query.GetAllProductsQuery;
import com.catalog.productapi.cqrs.query.GetProductByIdQuery;
import com.catalog.productapi.cqrs.query.ProductQueryHandler;
import com.catalog.productapi.cqrs.query.SearchProductsQuery;
import com.catalog.productapi.dto.product.ProductResponse;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductQueryHandlerTest {

    @Mock
    private ProductCacheStore productCacheStore;

    @InjectMocks
    private ProductQueryHandler handler;

    @Test
    void getAllProducts_delegatesToCacheStore() {
        ProductResponse p = new ProductResponse(1, "Phone", "5G", new BigDecimal("800.00"), new Date());
        when(productCacheStore.findAll()).thenReturn(List.of(p));

        List<ProductResponse> result = handler.handle(new GetAllProductsQuery()).join();

        assertEquals(1, result.size());
        assertEquals("Phone", result.get(0).getName());
    }

    @Test
    void getProductById_delegatesToCacheStore() {
        ProductResponse p = new ProductResponse(2, "Tablet", "OLED", new BigDecimal("600.00"), new Date());
        when(productCacheStore.findById(2)).thenReturn(p);

        ProductResponse result = handler.handle(new GetProductByIdQuery(2)).join();

        assertEquals(2, result.getId());
        assertEquals("Tablet", result.getName());
    }

    @Test
    void searchProducts_delegatesToCacheStore() {
        ProductResponse p = new ProductResponse(3, "Headphones", "ANC", new BigDecimal("199.00"), new Date());
        when(productCacheStore.search("head", new BigDecimal("100"), new BigDecimal("300")))
                .thenReturn(List.of(p));

        List<ProductResponse> result = handler.handle(
                new SearchProductsQuery("head", new BigDecimal("100"), new BigDecimal("300"))
        ).join();

        assertEquals(1, result.size());
        assertEquals("Headphones", result.get(0).getName());
    }

    @Test
    void searchProducts_whenMinPriceGreaterThanMaxPrice_throwsIllegalArgument() {
        SearchProductsQuery query = new SearchProductsQuery("head", new BigDecimal("500"), new BigDecimal("100"));

        assertThrows(IllegalArgumentException.class, () -> handler.handle(query));
    }
}
