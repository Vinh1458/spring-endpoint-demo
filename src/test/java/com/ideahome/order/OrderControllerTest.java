package com.ideahome.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reference pattern for list / search endpoint tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        Instant now = Instant.now();
        save("Alice Nguyen", OrderStatus.PAID, now.minusSeconds(300), false);
        save("Bob Tran", OrderStatus.PENDING, now.minusSeconds(200), false);
        save("alice smith", OrderStatus.PENDING, now.minusSeconds(100), false);
        save("Alice Deleted", OrderStatus.PAID, now, true);
    }

    private void save(String customer, OrderStatus status, Instant createdAt, boolean deleted) {
        Order order = new Order(customer, status, new BigDecimal("10.00"));
        order.setCreatedAt(createdAt);
        if (deleted) {
            order.setDeletedAt(Instant.now());
        }
        orderRepository.save(order);
    }

    @Test
    @WithMockUser
    void listOrders_withoutFilters_returnsNonDeletedNewestFirst() throws Exception {
        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[*].customerName",
                        contains("alice smith", "Bob Tran", "Alice Nguyen")));
    }

    @Test
    @WithMockUser
    void listOrders_filteredByStatus() throws Exception {
        mockMvc.perform(get("/orders").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].customerName", contains("alice smith", "Bob Tran")));
    }

    @Test
    @WithMockUser
    void listOrders_filteredByCustomerName_isCaseInsensitivePartialMatch() throws Exception {
        mockMvc.perform(get("/orders").param("customerName", "ALICE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].customerName", contains("alice smith", "Alice Nguyen")));
    }

    @Test
    @WithMockUser
    void listOrders_withBothFilters_appliesBoth() throws Exception {
        mockMvc.perform(get("/orders").param("status", "PAID").param("customerName", "alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].customerName", contains("Alice Nguyen")));
    }

    @Test
    @WithMockUser
    void listOrders_noMatch_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/orders").param("customerName", "nobody"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    @WithMockUser
    void listOrders_invalidStatus_returns400() throws Exception {
        mockMvc.perform(get("/orders").param("status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listOrders_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/orders"))
                .andExpect(status().isUnauthorized());
    }
}
