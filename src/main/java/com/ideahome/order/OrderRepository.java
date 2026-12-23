package com.ideahome.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByIdAndDeletedAtIsNull(Long id);

    List<Order> findAllByDeletedAtIsNull();

    /**
     * Non-deleted orders, newest first. Each filter is optional: pass null to skip it.
     * customerName matches case-insensitively on any part of the name.
     */
    @Query("""
            select o from Order o
            where o.deletedAt is null
              and (:status is null or o.status = :status)
              and (:customerName is null
                   or lower(o.customerName) like lower(concat('%', :customerName, '%')))
            order by o.createdAt desc, o.id desc
            """)
    List<Order> search(@Param("status") OrderStatus status, @Param("customerName") String customerName);
}
