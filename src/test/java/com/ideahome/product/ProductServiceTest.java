package com.ideahome.product;

import com.ideahome.audit.AuditLogService;
import com.ideahome.common.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private ProductService productService;

    private Product existing(Long id) {
        Product product = new Product("Laptop", new BigDecimal("999.99"), 1L);
        product.setId(id);
        return product;
    }

    private ProductRequest request(String name) {
        ProductRequest request = new ProductRequest();
        request.setName(name);
        request.setPrice(new BigDecimal("20.00"));
        request.setCategoryId(1L);
        return request;
    }

    @Test
    void delete_existingProduct_setsDeletedAtAndWritesAuditLog() {
        Product product = existing(1L);
        when(productRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(product));

        productService.delete(1L, "admin");

        assertThat(product.getDeletedAt()).isNotNull();
        verify(productRepository).save(product);
        verify(productRepository, never()).delete(any());
        verify(productRepository, never()).deleteById(any());
        verify(auditLogService).record("DELETE", "Product", 1L, "admin");
    }

    @Test
    void delete_missingOrDeletedProduct_throwsNotFoundAndWritesNoAuditLog() {
        when(productRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(99L, "admin"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Product 99 not found");
        verify(productRepository, never()).save(any());
        verify(auditLogService, never()).record(anyString(), anyString(), anyLong(), anyString());
    }

    @Test
    void create_savesProductAndWritesAuditLog() {
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product saved = inv.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        Product created = productService.create(request("Novel"), "user");

        assertThat(created.getName()).isEqualTo("Novel");
        assertThat(created.getDeletedAt()).isNull();
        verify(auditLogService).record("CREATE", "Product", 5L, "user");
    }

    @Test
    void update_existingProduct_changesFieldsAndWritesAuditLog() {
        Product product = existing(1L);
        when(productRepository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        Product updated = productService.update(1L, request("Laptop Pro"), "user");

        assertThat(updated.getName()).isEqualTo("Laptop Pro");
        assertThat(updated.getPrice()).isEqualByComparingTo("20.00");
        verify(auditLogService).record("UPDATE", "Product", 1L, "user");
    }

    @Test
    void update_missingProduct_throwsNotFoundAndWritesNoAuditLog() {
        when(productRepository.findByIdAndDeletedAtIsNull(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(99L, request("Laptop Pro"), "user"))
                .isInstanceOf(NotFoundException.class);
        verify(productRepository, never()).save(any());
        verify(auditLogService, never()).record(anyString(), anyString(), anyLong(), anyString());
    }
}
