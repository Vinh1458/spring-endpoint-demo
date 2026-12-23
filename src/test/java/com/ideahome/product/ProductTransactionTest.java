package com.ideahome.product;

import com.ideahome.audit.AuditLogService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

/**
 * Deliberately NOT @Transactional: a test-wide transaction would hide the rollback. The test
 * cleans up after itself because the in-memory database is shared with the other test classes.
 */
@SpringBootTest
class ProductTransactionTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductRepository productRepository;

    @MockitoBean
    private AuditLogService auditLogService;

    private Long productId;

    @BeforeEach
    void setUp() {
        productId = productRepository.save(new Product("Laptop", new BigDecimal("999.99"), 1L)).getId();
        doThrow(new IllegalStateException("audit store down"))
                .when(auditLogService).record(anyString(), anyString(), anyLong(), anyString());
    }

    @AfterEach
    void cleanUp() {
        productRepository.deleteAll();
    }

    private ProductRequest request(String name) {
        ProductRequest request = new ProductRequest();
        request.setName(name);
        request.setPrice(new BigDecimal("20.00"));
        request.setCategoryId(1L);
        return request;
    }

    @Test
    void auditFailureOnCreate_savesNothing() {
        assertThatThrownBy(() -> productService.create(request("Novel"), "user"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(productRepository.count()).isEqualTo(1);
    }

    @Test
    void auditFailureOnUpdate_keepsOldValues() {
        assertThatThrownBy(() -> productService.update(productId, request("Laptop Pro"), "user"))
                .isInstanceOf(IllegalStateException.class);

        Product product = productRepository.findById(productId).orElseThrow();
        assertThat(product.getName()).isEqualTo("Laptop");
        assertThat(product.getPrice()).isEqualByComparingTo("999.99");
    }

    @Test
    void auditFailureOnDelete_keepsProductActive() {
        assertThatThrownBy(() -> productService.delete(productId, "admin"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(productRepository.findById(productId).orElseThrow().getDeletedAt()).isNull();
    }
}
