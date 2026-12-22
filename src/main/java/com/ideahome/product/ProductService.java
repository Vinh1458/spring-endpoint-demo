package com.ideahome.product;

import com.ideahome.common.NotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> list() {
        return productRepository.findAllByDeletedAtIsNull();
    }

    public Product get(Long id) {
        return productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new NotFoundException("Product " + id + " not found"));
    }

    public Product create(ProductRequest request) {
        return productRepository.save(new Product(request.getName(), request.getPrice(), request.getCategoryId()));
    }

    public Product update(Long id, ProductRequest request) {
        Product product = get(id);
        product.setName(request.getName());
        product.setPrice(request.getPrice());
        product.setCategoryId(request.getCategoryId());
        product.setUpdatedAt(Instant.now());
        return productRepository.save(product);
    }

    // No delete() yet. Adding it (soft delete + audit log, matching CategoryService.delete)
    // is the task the spring-endpoint skill/agent is meant to perform.
}
