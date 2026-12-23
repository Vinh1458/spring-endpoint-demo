package com.ideahome.category;

import com.ideahome.audit.AuditLogRepository;
import com.ideahome.audit.AuditLogService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

/**
 * Reference pattern for write atomicity: a write and its audit entry commit or roll back together.
 *
 * Deliberately NOT @Transactional: a test-wide transaction would hide the rollback. Every test
 * cleans up after itself because the in-memory database is shared with the other test classes.
 */
@SpringBootTest
class CategoryTransactionTest {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @MockitoBean
    private AuditLogService auditLogService;

    private Long categoryId;

    @BeforeEach
    void setUp() {
        categoryId = categoryRepository.save(new Category("Books")).getId();
        doThrow(new IllegalStateException("audit store down"))
                .when(auditLogService).record(anyString(), anyString(), anyLong(), anyString());
    }

    @AfterEach
    void cleanUp() {
        categoryRepository.deleteAll();
        auditLogRepository.deleteAll();
    }

    private CategoryRequest request(String name) {
        CategoryRequest request = new CategoryRequest();
        request.setName(name);
        return request;
    }

    @Test
    void auditFailureOnCreate_savesNothing() {
        assertThatThrownBy(() -> categoryService.create(request("Games"), "user"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(categoryRepository.count()).isEqualTo(1);
    }

    @Test
    void auditFailureOnUpdate_keepsOldName() {
        assertThatThrownBy(() -> categoryService.update(categoryId, request("Comics"), "user"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(categoryRepository.findById(categoryId).orElseThrow().getName()).isEqualTo("Books");
    }

    @Test
    void auditFailureOnDelete_keepsCategoryActive() {
        assertThatThrownBy(() -> categoryService.delete(categoryId, "admin"))
                .isInstanceOf(IllegalStateException.class);

        assertThat(categoryRepository.findById(categoryId).orElseThrow().getDeletedAt()).isNull();
    }
}
