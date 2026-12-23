package com.ideahome.product;

import com.ideahome.audit.AuditLogService;
import com.ideahome.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final AuditLogService auditLogService;

    public ProductService(ProductRepository productRepository, AuditLogService auditLogService) {
        this.productRepository = productRepository;
        this.auditLogService = auditLogService;
    }

    public List<Product> list() {
        return productRepository.findAllByDeletedAtIsNull();
    }

    public Product get(Long id) {
        return productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Product " + id + " not found"));
    }

    @Transactional
    public Product create(ProductRequest request, String actor) {
        Product saved = productRepository.save(
                new Product(request.getName(), request.getPrice(), request.getCategoryId()));
        auditLogService.record("CREATE", "Product", saved.getId(), actor);
        return saved;
    }

    @Transactional
    public Product update(Long id, ProductRequest request, String actor) {
        Product product = get(id);
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        product.setCategoryId(request.getCategoryId());
        product.setUpdatedAt(Instant.now());
        Product saved = productRepository.save(product);
        auditLogService.record("UPDATE", "Product", id, actor);
        return saved;
    }

    @Transactional
    public void delete(Long id, String actor) {
        Product product = get(id);
        product.setDeletedAt(Instant.now());
        productRepository.save(product);
        auditLogService.record("DELETE", "Product", id, actor);
    }
}
