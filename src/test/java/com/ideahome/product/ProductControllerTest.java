package com.ideahome.product;

import com.ideahome.audit.AuditLog;
import com.ideahome.audit.AuditLogRepository;
import com.ideahome.category.Category;
import com.ideahome.category.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Delete tests copied from {@code CategoryControllerTest}. They define the expected behaviour of
 * {@code DELETE /products/{id}}, which is not implemented yet, so they fail until it is.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private Long productId;

    @BeforeEach
    void setUp() {
        Long categoryId = categoryRepository.save(new Category("Electronics")).getId();
        productId = productRepository.save(new Product("Laptop", new BigDecimal("999.99"), categoryId)).getId();
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deletingExistingProduct_softDeletesAndWritesAuditLog() throws Exception {
        mockMvc.perform(delete("/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        Product deleted = productRepository.findById(productId).orElseThrow();
        assertThat(deleted.getDeletedAt()).isNotNull();

        List<AuditLog> logs = auditLogRepository.findByEntityTypeAndEntityId("Product", productId);
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).getAction()).isEqualTo("DELETE");
        assertThat(logs.get(0).getActor()).isEqualTo("admin");
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deletingMissingProduct_returns404() throws Exception {
        mockMvc.perform(delete("/products/{id}", 999_999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deletingAlreadyDeletedProduct_returns404() throws Exception {
        mockMvc.perform(delete("/products/{id}", productId)).andExpect(status().isOk());

        mockMvc.perform(delete("/products/{id}", productId))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void gettingDeletedProduct_returns404AndListExcludesIt() throws Exception {
        mockMvc.perform(delete("/products/{id}", productId)).andExpect(status().isOk());

        mockMvc.perform(get("/products/{id}", productId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void nonAdminCannotDeleteProduct() throws Exception {
        mockMvc.perform(delete("/products/{id}", productId))
                .andExpect(status().isForbidden());

        assertThat(productRepository.findById(productId).orElseThrow().getDeletedAt()).isNull();
    }
}
