package com.ideahome.order;

import com.ideahome.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Reference pattern for list / search endpoints: optional filters as query params,
 * soft-deleted rows excluded, result wrapped in ApiResponse.
 */
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // GET /orders?status=PAID&customerName=ali
    @GetMapping
    public ApiResponse<List<Order>> listOrders(@RequestParam(required = false) OrderStatus status,
                                               @RequestParam(required = false) String customerName) {
        return ApiResponse.success(orderService.listOrders(status, customerName));
    }
}
