package com.ecommerce.service;

import com.ecommerce.dto.ProductRequest;
import com.ecommerce.entity.Product;
import com.ecommerce.exception.ProductNotFoundException;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.util.IdGenerator;
import com.ecommerce.util.LockManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock  ProductRepository productRepository;
    @Mock  IdGenerator idGenerator;
    @Mock  LockManager lockManager;
    @Mock  LoggingService loggingService;
    @InjectMocks ProductService productService;

    private Product sampleProduct;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id("prod-001")
                .name("Test Product")
                .price(new BigDecimal("99.99"))
                .stock(100)
                .reservedStock(0)
                .active(true)
                .build();

        sampleRequest = ProductRequest.builder()
                .name("Test Product")
                .price(new BigDecimal("99.99"))
                .stock(100)
                .category("Electronics")
                .build();
    }

    @Test
    @DisplayName("createProduct — saves product and returns it")
    void createProduct_success() {
        when(idGenerator.generateId()).thenReturn("prod-001");
        when(productRepository.save(any())).thenReturn(sampleProduct);

        Product result = productService.createProduct(sampleRequest);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Test Product");
        verify(productRepository).save(any(Product.class));
        verify(loggingService).log(eq("PRODUCT"), any(), eq("CREATED"), any(), any());
    }

    @Test
    @DisplayName("getProduct — returns product when found")
    void getProduct_found() {
        when(productRepository.findById("prod-001")).thenReturn(Optional.of(sampleProduct));
        Product result = productService.getProduct("prod-001");
        assertThat(result.getId()).isEqualTo("prod-001");
    }

    @Test
    @DisplayName("getProduct — throws ProductNotFoundException when missing")
    void getProduct_notFound() {
        when(productRepository.findById("missing")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> productService.getProduct("missing"))
                .isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    @DisplayName("getAllProducts — returns only active products")
    void getAllProducts_activeOnly() {
        when(productRepository.findByActiveTrue()).thenReturn(List.of(sampleProduct));
        List<Product> products = productService.getAllProducts();
        assertThat(products).hasSize(1);
        assertThat(products.get(0).isActive()).isTrue();
    }

    @Test
    @DisplayName("deleteProduct — soft deletes by setting active=false")
    void deleteProduct_softDelete() {
        when(productRepository.findById("prod-001")).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any())).thenReturn(sampleProduct);

        productService.deleteProduct("prod-001");

        assertThat(sampleProduct.isActive()).isFalse();
        verify(productRepository).save(sampleProduct);
    }

    @Test
    @DisplayName("restockProduct — increases stock by given quantity")
    void restockProduct_increasesStock() {
        when(productRepository.findById("prod-001")).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any())).thenReturn(sampleProduct);
        when(lockManager.executeWithLock(anyString(), any())).thenAnswer(inv ->
                ((java.util.function.Supplier<?>) inv.getArgument(1)).get());

        Product result = productService.restockProduct("prod-001", 50);

        assertThat(sampleProduct.getStock()).isEqualTo(150);
    }
}
