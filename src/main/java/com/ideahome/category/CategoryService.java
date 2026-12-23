package com.ideahome.category;

import com.ideahome.audit.AuditLogService;
import com.ideahome.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    public Category create(CategoryRequest request, String actor) {
        Category saved = categoryRepository.save(new Category(request.getName()));
        auditLogService.record("CREATE", "Category", saved.getId(), actor);
        return saved;
    }

    @Transactional
    public Category update(Long id, CategoryRequest request, String actor) {
        Category category = get(id);
        category.setName(request.getName());
        category.setUpdatedAt(Instant.now());
        Category saved = categoryRepository.save(category);
        auditLogService.record("UPDATE", "Category", id, actor);
        return saved;
    }

    @Transactional
    public void delete(Long id, String actor) {
        Category category = get(id);
        category.setDeletedAt(Instant.now());
        categoryRepository.save(category);
        auditLogService.record("DELETE", "Category", id, actor);
    }
}
