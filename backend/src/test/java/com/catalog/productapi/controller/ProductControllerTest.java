package com.catalog.productapi.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalog.productapi.cqrs.command.CreateProductCommand;
import com.catalog.productapi.cqrs.command.DeleteProductCommand;
import com.catalog.productapi.cqrs.command.ProductCommandHandler;
import com.catalog.productapi.cqrs.command.UpdateProductCommand;
import com.catalog.productapi.cqrs.query.GetAllProductsQuery;
import com.catalog.productapi.cqrs.query.GetProductByIdQuery;
import com.catalog.productapi.cqrs.query.ProductQueryHandler;
import com.catalog.productapi.cqrs.query.SearchProductsQuery;
import com.catalog.productapi.dto.product.ProductRequest;
import com.catalog.productapi.dto.product.ProductResponse;
import com.catalog.productapi.exception.GlobalExceptionHandler;
import com.catalog.productapi.exception.ResourceNotFoundException;
import com.catalog.productapi.security.CustomUserDetailsService;
import com.catalog.productapi.security.JwtAuthenticationFilter;
import com.catalog.productapi.security.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductQueryHandler productQueryHandler;

    @MockBean
    private ProductCommandHandler productCommandHandler;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @DisplayName("GET /api/products returns list of products")
    void getAllProducts_returnsList() throws Exception {
        ProductResponse p1 = new ProductResponse(1, "Laptop", "Workstation", new BigDecimal("1500.00"), new Date());
        when(productQueryHandler.handle(any(GetAllProductsQuery.class)))
                .thenReturn(CompletableFuture.completedFuture(List.of(p1)));

        MvcResult mvcResult = mockMvc.perform(get("/api/products"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].name").value("Laptop"));
    }

    @Test
    @DisplayName("GET /api/products/{id} returns single product")
    void getProductById_returnsProduct() throws Exception {
        ProductResponse product = new ProductResponse(2, "Keyboard", "Mechanical", new BigDecimal("120.50"), new Date());
        when(productQueryHandler.handle(any(GetProductByIdQuery.class)))
                .thenReturn(CompletableFuture.completedFuture(product));

        MvcResult mvcResult = mockMvc.perform(get("/api/products/2"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Keyboard"))
                .andExpect(jsonPath("$.data.price").value(120.50));
    }

    @Test
    @DisplayName("GET /api/products/{id} returns 404 when product does not exist")
    void getProductById_whenNotFound_returns404() throws Exception {
        when(productQueryHandler.handle(any(GetProductByIdQuery.class)))
                .thenReturn(CompletableFuture.failedFuture(new ResourceNotFoundException("Product not found with id: 99")));

        MvcResult mvcResult = mockMvc.perform(get("/api/products/99"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Product not found with id: 99"));
    }

    @Test
    @DisplayName("GET /api/products/search returns filtered products")
    void searchProducts_returnsFilteredList() throws Exception {
        ProductResponse product = new ProductResponse(3, "Mouse", "Wireless", new BigDecimal("45.00"), new Date());
        when(productQueryHandler.handle(any(SearchProductsQuery.class)))
                .thenReturn(CompletableFuture.completedFuture(List.of(product)));

        MvcResult mvcResult = mockMvc.perform(get("/api/products/search")
                        .param("name", "mou")
                        .param("minPrice", "20")
                        .param("maxPrice", "100"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("Mouse"));
    }

    @Test
    @DisplayName("POST /api/products creates product and returns 201")
    void createProduct_withValidPayload_returns201() throws Exception {
        ProductRequest req = new ProductRequest("Monitor", "4K IPS", new BigDecimal("399.99"));
        ProductResponse created = new ProductResponse(4, "Monitor", "4K IPS", new BigDecimal("399.99"), new Date());
        when(productCommandHandler.handle(any(CreateProductCommand.class)))
                .thenReturn(CompletableFuture.completedFuture(created));

        MvcResult mvcResult = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(4))
                .andExpect(jsonPath("$.data.name").value("Monitor"));
    }

    @Test
    @DisplayName("POST /api/products returns 400 when validation fails")
    void createProduct_withInvalidPayload_returns400() throws Exception {
        ProductRequest invalid = new ProductRequest("", "desc", new BigDecimal("-5.00"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.name").exists())
                .andExpect(jsonPath("$.validationErrors.price").exists());
    }

    @Test
    @DisplayName("PUT /api/products/{id} updates product and returns 200")
    void updateProduct_returnsUpdatedProduct() throws Exception {
        ProductRequest req = new ProductRequest("Monitor Pro", "5K IPS", new BigDecimal("699.00"));
        ProductResponse updated = new ProductResponse(4, "Monitor Pro", "5K IPS", new BigDecimal("699.00"), new Date());
        when(productCommandHandler.handle(any(UpdateProductCommand.class)))
                .thenReturn(CompletableFuture.completedFuture(updated));

        MvcResult mvcResult = mockMvc.perform(put("/api/products/4")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Monitor Pro"))
                .andExpect(jsonPath("$.data.price").value(699.00));
    }

    @Test
    @DisplayName("DELETE /api/products/{id} deletes product and returns 200")
    void deleteProduct_returns200() throws Exception {
        when(productCommandHandler.handle(any(DeleteProductCommand.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        MvcResult mvcResult = mockMvc.perform(delete("/api/products/4"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Product deleted successfully"));
    }
}
