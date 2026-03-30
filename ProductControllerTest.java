package com.ecommerce.controller;

import com.ecommerce.dto.ProductRequest;
import com.ecommerce.entity.Product;
import com.ecommerce.exception.GlobalExceptionHandler;
import com.ecommerce.exception.ProductNotFoundException;
import com.ecommerce.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock ProductService productService;
    @InjectMocks ProductController productController;

    MockMvc mockMvc;
    ObjectMapper objectMapper = new ObjectMapper();

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(productController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        sampleProduct = Product.builder()
                .id("prod-001")
                .name("Test Product")
                .price(new BigDecimal("99.99"))
                .stock(100)
                .reservedStock(0)
                .active(true)
                .build();
    }

    @Test
    @DisplayName("GET /api/products — returns 200 with product list")
    void getAllProducts_returns200() throws Exception {
        when(productService.getAllProducts()).thenReturn(List.of(sampleProduct));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value("prod-001"))
                .andExpect(jsonPath("$.data[0].name").value("Test Product"));
    }

    @Test
    @DisplayName("GET /api/products/{id} — returns 200 when found")
    void getProduct_found() throws Exception {
        when(productService.getProduct("prod-001")).thenReturn(sampleProduct);

        mockMvc.perform(get("/api/products/prod-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("prod-001"));
    }

    @Test
    @DisplayName("GET /api/products/{id} — returns 404 when not found")
    void getProduct_notFound() throws Exception {
        when(productService.getProduct("bad")).thenThrow(new ProductNotFoundException("bad"));

        mockMvc.perform(get("/api/products/bad"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /api/products — returns 201 on success")
    void createProduct_returns201() throws Exception {
        ProductRequest req = ProductRequest.builder()
                .name("Test Product").price(new BigDecimal("99.99")).stock(100).build();
        when(productService.createProduct(any())).thenReturn(sampleProduct);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value("prod-001"));
    }

    @Test
    @DisplayName("POST /api/products — returns 400 when name is blank")
    void createProduct_validationFails() throws Exception {
        ProductRequest req = ProductRequest.builder()
                .name("").price(new BigDecimal("99.99")).stock(100).build();

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("DELETE /api/products/{id} — returns 200")
    void deleteProduct_returns200() throws Exception {
        doNothing().when(productService).deleteProduct("prod-001");

        mockMvc.perform(delete("/api/products/prod-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
