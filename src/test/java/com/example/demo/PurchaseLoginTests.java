package com.example.demo;

import com.example.demo.repository.AccountRepository;
import com.example.demo.repository.OrderHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:purchase_login_tests")
@AutoConfigureMockMvc
class PurchaseLoginTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired AccountRepository accounts;
    @Autowired OrderHistoryRepository orders;
    @Autowired PasswordEncoder passwords;

    @BeforeEach
    void prepareAccount() {
        if (accounts.findByEmail("buyer@example.com").isEmpty()) {
            accounts.register("購入者", "buyer@example.com", passwords.encode("donutPass123"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/checkout", "/checkout/complete"})
    void purchaseRequiresLoginAndResumesWithoutAutomaticallyCharging(String path) throws Exception {
        var session = new MockHttpSession();
        mvc.perform(post("/cart/add").session(session).with(csrf())
                        .param("itemId", "1").param("quantity", "1"))
                .andExpect(redirectedUrl("/cart"));
        Object cart = session.getAttribute("cart");
        Integer stockBefore = jdbc.queryForObject("SELECT stock_quantity FROM items WHERE id = 1", Integer.class);
        long ordersBefore = orders.count();

        var purchase = path.equals("/checkout") ? get(path) : post(path).with(csrf());
        mvc.perform(purchase.session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"))
                .andExpect(unauthenticated());
        assertEquals(stockBefore, jdbc.queryForObject("SELECT stock_quantity FROM items WHERE id = 1", Integer.class));
        assertEquals(ordersBefore, orders.count());
        assertSame(cart, session.getAttribute("cart"));

        mvc.perform(post("/login").session(session).with(csrf())
                        .param("email", "buyer@example.com").param("password", "incorrect"))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
        mvc.perform(post("/login").session(session).with(csrf())
                        .param("email", "buyer@example.com").param("password", "donutPass123"))
                .andExpect(redirectedUrl("/checkout"))
                .andExpect(authenticated().withUsername("buyer@example.com"));
        assertSame(cart, session.getAttribute("cart"));
        mvc.perform(get("/checkout").session(session))
                .andExpect(status().isOk()).andExpect(view().name("checkout"));
        assertEquals(stockBefore, jdbc.queryForObject("SELECT stock_quantity FROM items WHERE id = 1", Integer.class));
        assertEquals(ordersBefore, orders.count());

        mvc.perform(post("/checkout/complete").session(session).with(csrf()))
                .andExpect(status().isOk()).andExpect(view().name("order-complete"));
        assertEquals(stockBefore - 1, jdbc.queryForObject("SELECT stock_quantity FROM items WHERE id = 1", Integer.class));
        assertEquals(ordersBefore + 1, orders.count());
        assertNull(session.getAttribute("cart"));
    }
}
