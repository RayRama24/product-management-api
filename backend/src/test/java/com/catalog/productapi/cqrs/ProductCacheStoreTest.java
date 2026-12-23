package com.catalog.productapi.cqrs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.catalog.productapi.cqrs.cache.ProductCacheStore;
import com.catalog.productapi.dto.product.ProductResponse;
import com.catalog.productapi.entity.Product;
import com.catalog.productapi.exception.ResourceNotFoundException;
import com.catalog.productapi.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class ProductCacheStoreTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductCacheStore cacheStore;

    private Product sampleProduct() {
        Product p = new Product();
        p.setId(1);
        p.setName("Speaker");
        p.setDescription("Bluetooth");
        p.setPrice(new BigDecimal("99.99"));
        p.setCreatedAt(new Date());
        return p;
    }

    @Test
    void findAll_returnsMappedResponses() {
        when(productRepository.findAll(any(Sort.class))).thenReturn(List.of(sampleProduct()));

        List<ProductResponse> list = cacheStore.findAll();

        assertEquals(1, list.size());
        assertEquals("Speaker", list.get(0).getName());
    }

    @Test
    void findById_whenFound_returnsResponse() {
        when(productRepository.findById(1)).thenReturn(Optional.of(sampleProduct()));

        ProductResponse res = cacheStore.findById(1);

        assertEquals(1, res.getId());
        assertEquals("Speaker", res.getName());
    }

    @Test
    void findById_whenMissing_throwsResourceNotFound() {
        when(productRepository.findById(404)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> cacheStore.findById(404));
    }

    @Test
    @SuppressWarnings("unchecked")
    void search_queriesRepositoryWithSpecification() {
        when(productRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(sampleProduct()));

        List<ProductResponse> list = cacheStore.search("speak", new BigDecimal("50"), new BigDecimal("150"));

        assertEquals(1, list.size());
        assertEquals("Speaker", list.get(0).getName());
    }

    @Test
    void evictAllProductCaches_executesWithoutError() {
        cacheStore.evictAllProductCaches();
    }
}
