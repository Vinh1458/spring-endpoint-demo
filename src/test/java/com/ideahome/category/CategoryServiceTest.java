package com.ideahome.category;

import com.ideahome.audit.AuditLogService;
import com.ideahome.common.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Reference pattern for service tests: plain JUnit + Mockito, no Spring context.
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private CategoryService categoryService;

    private Category existing(Long id, String name) {
        Category category = new Category(name);
        category.setId(id);
        return category;
    }

    private CategoryRequest request(String name) {
        CategoryRequest request = new CategoryRequest();
        request.setName(name);
        return request;
    }

    @Test
    void list_returnsOnlyNonDeletedCategories() {
        List<Category> categories = List.of(existing(1L, "Books"), existing(2L, "Games"));
        when(categoryRepository.findAllByDeletedAtIsNull()).thenReturn(categories);

        assertThat(categoryService.list()).isEqualTo(categories);
    }

    @Test
    void get_existingCategory_returnsIt() {
        Category category = existing(1L, "Books");
        when(categoryRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(category));

        assertThat(categoryService.get(1L)).isSameAs(category);
    }

    @Test
    void get_missingOrDeletedCategory_throwsNotFound() {
        when(categoryRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.get(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Category 99 not found");
    }

    @Test
    void create_savesCategoryAndWritesAuditLog() {
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category saved = inv.getArgument(0);
            saved.setId(7L);
            return saved;
        });

        Category created = categoryService.create(request("Books"), "user");

        assertThat(created.getName()).isEqualTo("Books");
        assertThat(created.getCreatedAt()).isNotNull();
        assertThat(created.getDeletedAt()).isNull();
        verify(auditLogService).record("CREATE", "Category", 7L, "user");
    }

    @Test
    void update_existingCategory_changesNameAndWritesAuditLog() {
        Category category = existing(1L, "Books");
        Instant before = category.getUpdatedAt();
        when(categoryRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(category));
        when(categoryRepository.save(category)).thenReturn(category);

        Category updated = categoryService.update(1L, request("Comics"), "user");

        assertThat(updated.getName()).isEqualTo("Comics");
        assertThat(updated.getUpdatedAt()).isAfterOrEqualTo(before);
        verify(auditLogService).record("UPDATE", "Category", 1L, "user");
    }

    @Test
    void update_missingCategory_throwsNotFoundAndSavesNothing() {
        when(categoryRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.update(99L, request("Comics"), "user"))
                .isInstanceOf(NotFoundException.class);
        verify(categoryRepository, never()).save(any());
        verify(auditLogService, never()).record(anyString(), anyString(), anyLong(), anyString());
    }

    @Test
    void delete_existingCategory_setsDeletedAtAndWritesAuditLog() {
        Category category = existing(1L, "Books");
        when(categoryRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(category));

        categoryService.delete(1L, "admin");

        assertThat(category.getDeletedAt()).isNotNull();
        verify(categoryRepository).save(category);
        verify(categoryRepository, never()).delete(any());
        verify(auditLogService).record("DELETE", "Category", 1L, "admin");
    }

    @Test
    void delete_missingCategory_throwsNotFoundAndWritesNoAuditLog() {
        when(categoryRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.delete(99L, "admin"))
                .isInstanceOf(NotFoundException.class);
        verify(auditLogService, never()).record(anyString(), anyString(), anyLong(), anyString());
    }
}
