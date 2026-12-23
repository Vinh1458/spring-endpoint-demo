package com.ideahome.order;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public List<Order> listOrders(OrderStatus status, String customerName) {
        String name = StringUtils.hasText(customerName) ? customerName.trim() : null;
        return orderRepository.search(status, name);
    }
}
