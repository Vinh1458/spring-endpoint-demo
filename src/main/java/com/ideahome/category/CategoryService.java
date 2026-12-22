package com.ideahome.category;

import com.ideahome.audit.AuditLogService;
import com.ideahome.common.NotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final AuditLogService auditLogService;

    public CategoryService(CategoryRepository categoryRepository, AuditLogService auditLogService) {
        this.categoryRepository = categoryRepository;
        this.auditLogService = auditLogService;
    }

    public List<Category> list() {
        return categoryRepository.findAllByDeletedAtIsNull();
    }

    public Category get(Long id) {
        return categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Category " + id + " not found"));
    }

    public Category create(CategoryRequest request) {
        return categoryRepository.save(new Category(request.getName()));
    }

    public Category update(Long id, CategoryRequest request) {
        Category category = get(id);
        category.setName(request.getName());
        category.setUpdatedAt(Instant.now());
        return categoryRepository.save(category);
    }

    public void delete(Long id, String actor) {
        Category category = get(id);
        category.setDeletedAt(Instant.now());
        categoryRepository.save(category);
        auditLogService.record("DELETE", "Category", id, actor);
    }
}
