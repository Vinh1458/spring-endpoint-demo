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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Extra DELETE /products/{id} checks based on the skill review: error bodies use ApiResponse,
 * unauthenticated access, and the soft delete + audit entry being one transaction.
 *
 * Deliberately NOT @Transactional: the rollback test needs real commits. Every test cleans up
 * after itself because the in-memory database is shared with the other test classes.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProductDeleteReviewTest {

    @Autowired
    private MockMvc mockMvc;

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
    }

    @AfterEach
    void cleanUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        auditLogRepository.deleteAll();
    }

    // Review: "400 responses have no pattern to follow ... responses don't use ApiResponse"
    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void nonNumericId_returns400WithApiResponseBody() throws Exception {
        mockMvc.perform(delete("/products/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    // Review: "the test rules should require checking the response body"
    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void missingProduct_returns404WithApiResponseBody() throws Exception {
        mockMvc.perform(delete("/products/{id}", 999_999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Product 999999 not found"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    // Review: "The 401 case is also missing from the checklist"
    @Test
    void unauthenticated_returns401AndDeletesNothing() throws Exception {
        mockMvc.perform(delete("/products/{id}", productId))
                .andExpect(status().isUnauthorized());

        assertThat(productRepository.findById(productId).orElseThrow().getDeletedAt()).isNull();
    }

    // Review: "the save and the audit write aren't in one @Transactional method.
    //          If the audit fails, the change is still saved"
    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void auditFailure_rollsBackSoftDelete() {
        doThrow(new IllegalStateException("audit store down"))
                .when(auditLogService).record(anyString(), anyString(), anyLong(), anyString());

        try {
            mockMvc.perform(delete("/products/{id}", productId));
        } catch (Exception expected) {
            // No handler for this exception type, so MockMvc rethrows it. The DB state is what matters.
        }

        assertThat(productRepository.findById(productId).orElseThrow().getDeletedAt())
                .as("product must not stay soft-deleted when its audit entry could not be written")
                .isNull();
    }
}
