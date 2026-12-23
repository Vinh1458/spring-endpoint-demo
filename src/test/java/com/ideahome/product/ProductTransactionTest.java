package com.ideahome.product;

import com.ideahome.audit.AuditLogRepository;
import com.ideahome.audit.AuditLogService;
import com.ideahome.category.Category;
import com.ideahome.category.CategoryRepository;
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
 * Write atomicity for ProductService.delete(), like CategoryTransactionTest.
 * Deliberately NOT @Transactional (it would hide the rollback); cleans up after each test.
 */
@SpringBootTest
class ProductTransactionTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @MockitoBean
    private AuditLogService auditLogService;

    private Long productId;

    @BeforeEach
    void setUp() {
        Long categoryId = categoryRepository.save(new Category("Electronics")).getId();
        productId = productRepository.save(new Product("Laptop", new BigDecimal("999.99"), categoryId)).getId();
        doThrow(new IllegalStateException("audit store down"))
                .when(auditLogService).record(anyString(), anyString(), anyLong(), anyString());
    }

    @AfterEach
    void cleanUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        auditLogRepository.deleteAll();
    }

    @Test
    void auditFailureOnDelete_keepsProductActive() {
        assertThatThrownBy(() -> productService.delete(productId, "admin"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(productRepository.findById(productId).orElseThrow().getDeletedAt()).isNull();
    }
}
