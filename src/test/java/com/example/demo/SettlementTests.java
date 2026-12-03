package com.example.demo;

import com.example.demo.controller.AdminController;
import com.example.demo.repository.OrderHistoryRepository;
import com.example.demo.repository.StockOrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * settlement側の機能（疑似決済・在庫連動・注文履歴・管理者画面）が
 * 統合後も動くことを確認するテスト。
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:settlement_tests")
@AutoConfigureMockMvc
class SettlementTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired OrderHistoryRepository orderHistory;
    @Autowired StockOrderRepository stockOrders;

    @Test
    @WithMockUser
    void checkoutDecrementsStockAndRecordsOrderHistory() throws Exception {
        var session = new MockHttpSession();
        Integer before = jdbc.queryForObject("SELECT stock_quantity FROM items WHERE id = 1", Integer.class);
        long ordersBefore = orderHistory.count();

        mvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("itemId", "1").param("quantity", "2"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/cart"));
        mvc.perform(get("/checkout").session(session)).andExpect(status().isOk())
                .andExpect(view().name("checkout"));
        mvc.perform(post("/checkout/complete").session(session).with(csrf())
                        .param("paymentMethod", "クレジットカード（疑似）"))
                .andExpect(status().isOk()).andExpect(view().name("order-complete"));

        Integer after = jdbc.queryForObject("SELECT stock_quantity FROM items WHERE id = 1", Integer.class);
        assertEquals(before - 2, after);
        assertEquals(ordersBefore + 1, orderHistory.count());
    }

    @Test
    void adminPagesRequireAdminSessionAndStockOrderWorks() throws Exception {
        mvc.perform(get("/admin/dashboard")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));

        var admin = new MockHttpSession();
        admin.setAttribute(AdminController.ADMIN_SESSION_KEY, "admin");
        mvc.perform(get("/admin/dashboard").session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"));
        mvc.perform(get("/admin/orders").session(admin)).andExpect(status().isOk())
                .andExpect(view().name("admin/orders"));

        Integer before = jdbc.queryForObject("SELECT stock_quantity FROM items WHERE id = 2", Integer.class);
        long stockOrdersBefore = stockOrders.count();
        mvc.perform(post("/admin/inventory/order").session(admin).with(csrf())
                        .param("itemId", "2").param("orderQuantity", "5"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/inventory"));
        Integer after = jdbc.queryForObject("SELECT stock_quantity FROM items WHERE id = 2", Integer.class);
        assertEquals(before + 5, after);
        assertEquals(stockOrdersBefore + 1, stockOrders.count());
    }
}
