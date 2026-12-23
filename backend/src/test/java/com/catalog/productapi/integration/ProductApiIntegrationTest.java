package com.catalog.productapi.integration;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalog.productapi.config.CacheConfig;
import com.catalog.productapi.dto.auth.LoginRequest;
import com.catalog.productapi.dto.auth.RegisterRequest;
import com.catalog.productapi.dto.product.ProductRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CacheManager cacheManager;

    @Test
    @DisplayName("Full lifecycle: auth, protected CRUD, search, caching, and error handling")
    void fullProductManagementFlow() throws Exception {
        // 1. Unauthenticated request is rejected with 401 JSON error
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. Register a new user
        RegisterRequest register = new RegisterRequest("tester", "tester@example.com", "strongPass1");
        MvcResult regAsync = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(regAsync))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.token").isNotEmpty());

        // 3. Login and extract JWT token
        LoginRequest login = new LoginRequest("tester", "strongPass1");
        MvcResult loginAsync = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(request().asyncStarted())
                .andReturn();

        String loginBody = mockMvc.perform(asyncDispatch(loginAsync))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode loginJson = objectMapper.readTree(loginBody);
        String token = loginJson.path("data").path("token").asText();
        String authHeader = "Bearer " + token;

        // 4. Create two products
        ProductRequest req1 = new ProductRequest("MacBook Pro", "M3 Laptop", new BigDecimal("1999.99"));
        MvcResult create1Async = mockMvc.perform(post("/api/products")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(request().asyncStarted())
                .andReturn();

        String create1Body = mockMvc.perform(asyncDispatch(create1Async))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("MacBook Pro"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        int productId = objectMapper.readTree(create1Body).path("data").path("id").asInt();

        ProductRequest req2 = new ProductRequest("USB-C Hub", "7-in-1 Adapter", new BigDecimal("49.50"));
        MvcResult create2Async = mockMvc.perform(post("/api/products")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(create2Async)).andExpect(status().isCreated());

        // 5. Get all products (populates Caffeine cache)
        MvcResult listAsync = mockMvc.perform(get("/api/products")
                        .header("Authorization", authHeader))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(listAsync))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        assertNotNull(cacheManager.getCache(CacheConfig.PRODUCTS_ALL_CACHE).get("all"));

        // 6. Get by ID
        MvcResult byIdAsync = mockMvc.perform(get("/api/products/" + productId)
                        .header("Authorization", authHeader))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(byIdAsync))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(productId));

        // 7. Search by name and price range
        MvcResult searchAsync = mockMvc.perform(get("/api/products/search")
                        .header("Authorization", authHeader)
                        .param("name", "hub")
                        .param("minPrice", "10")
                        .param("maxPrice", "100"))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(searchAsync))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("USB-C Hub"));

        // 8. Invalid price range returns 400
        MvcResult badSearchAsync = mockMvc.perform(get("/api/products/search")
                        .header("Authorization", authHeader)
                        .param("minPrice", "500")
                        .param("maxPrice", "100"))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(badSearchAsync))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 9. Update product
        ProductRequest updateReq = new ProductRequest("MacBook Pro 16", "Updated M3 Max", new BigDecimal("2499.00"));
        MvcResult updateAsync = mockMvc.perform(put("/api/products/" + productId)
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(updateAsync))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("MacBook Pro 16"))
                .andExpect(jsonPath("$.data.price").value(2499.00));

        // 10. Delete product and verify 404 afterwards
        MvcResult deleteAsync = mockMvc.perform(delete("/api/products/" + productId)
                        .header("Authorization", authHeader))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(deleteAsync))
                .andExpect(status().isOk());

        MvcResult afterDeleteAsync = mockMvc.perform(get("/api/products/" + productId)
                        .header("Authorization", authHeader))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(afterDeleteAsync))
                .andExpect(status().isNotFound());
    }
}
