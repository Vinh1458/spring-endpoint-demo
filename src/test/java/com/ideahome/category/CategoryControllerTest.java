package com.ideahome.category;

import com.ideahome.audit.AuditLog;
import com.ideahome.audit.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reference pattern: this is the test shape every delete endpoint in this project should match.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private Long categoryId;

    @BeforeEach
    void setUp() {
        categoryId = categoryRepository.save(new Category("Electronics")).getId();
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deletingExistingCategory_softDeletesAndWritesAuditLog() throws Exception {
        mockMvc.perform(delete("/categories/{id}", categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        Category deleted = categoryRepository.findById(categoryId).orElseThrow();
        assertThat(deleted.getDeletedAt()).isNotNull();

        List<AuditLog> logs = auditLogRepository.findByEntityTypeAndEntityId("Category", categoryId);
        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).getAction()).isEqualTo("DELETE");
        assertThat(logs.get(0).getActor()).isEqualTo("admin");
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deletingMissingCategory_returns404() throws Exception {
        mockMvc.perform(delete("/categories/{id}", 999_999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void deletingAlreadyDeletedCategory_returns404() throws Exception {
        mockMvc.perform(delete("/categories/{id}", categoryId)).andExpect(status().isOk());

        mockMvc.perform(delete("/categories/{id}", categoryId))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void gettingDeletedCategory_returns404AndListExcludesIt() throws Exception {
        mockMvc.perform(delete("/categories/{id}", categoryId)).andExpect(status().isOk());

        mockMvc.perform(get("/categories/{id}", categoryId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    @WithMockUser(username = "user", roles = "USER")
    void nonAdminCannotDeleteCategory() throws Exception {
        mockMvc.perform(delete("/categories/{id}", categoryId))
                .andExpect(status().isForbidden());

        assertThat(categoryRepository.findById(categoryId).orElseThrow().getDeletedAt()).isNull();
    }
}
