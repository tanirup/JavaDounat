package com.example.demo;

import com.example.demo.controller.AdminController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 管理者ダッシュボードからの新商品追加（写真・アレルギー情報つき）を確認するテスト。
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:admin_product_tests")
@AutoConfigureMockMvc
class AdminProductTests {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void itemNewPageRequiresAdminSession() throws Exception {
        mvc.perform(get("/admin/items/new"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login"));
    }

    @Test
    void createdItemWithAllergensAppearsInItemList() throws Exception {
        var admin = new MockHttpSession();
        admin.setAttribute(AdminController.ADMIN_SESSION_KEY, "admin");

        var image = new MockMultipartFile("image", "berry.png", "image/png", new byte[]{1, 2, 3});
        mvc.perform(multipart("/admin/items/new").file(image).session(admin).with(csrf())
                        .param("name", "テストベリー")
                        .param("price", "300")
                        .param("stockQuantity", "20")
                        .param("description", "テスト用商品")
                        .param("allergens", "小麦", "卵"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        Long id = jdbc.queryForObject("SELECT id FROM items WHERE name = 'テストベリー'", Long.class);
        String imageUrl = jdbc.queryForObject("SELECT image_url FROM items WHERE id = ?", String.class, id);
        org.junit.jupiter.api.Assertions.assertTrue(imageUrl.startsWith("/item-images/"));
        Integer allergenCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM item_allergens WHERE item_id = ?", Integer.class, id);
        assertEquals(2, allergenCount);

        mvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("テストベリー")));
        mvc.perform(get("/items/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("登録済み情報")));
    }

    @Test
    void hiddenItemDisappearsFromItemListAndReturnsWhenPublic() throws Exception {
        var admin = new MockHttpSession();
        admin.setAttribute(AdminController.ADMIN_SESSION_KEY, "admin");

        mvc.perform(multipart("/admin/items/new").session(admin).with(csrf())
                        .param("name", "非公開テストドーナツ")
                        .param("price", "200")
                        .param("stockQuantity", "10"))
                .andExpect(status().is3xxRedirection());
        Long id = jdbc.queryForObject("SELECT id FROM items WHERE name = '非公開テストドーナツ'", Long.class);

        // 非公開にする → 商品一覧と詳細から消える
        mvc.perform(post("/admin/items/" + id + "/visibility").session(admin).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/inventory"));
        mvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("非公開テストドーナツ"))));
        mvc.perform(get("/items/" + id)).andExpect(status().isNotFound());

        // 公開に戻す → また表示される（データは残っている）
        mvc.perform(post("/admin/items/" + id + "/visibility").session(admin).with(csrf()))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("非公開テストドーナツ")));
    }

    @Test
    void deletedItemDisappearsFromItemList() throws Exception {
        var admin = new MockHttpSession();
        admin.setAttribute(AdminController.ADMIN_SESSION_KEY, "admin");

        mvc.perform(multipart("/admin/items/new").session(admin).with(csrf())
                        .param("name", "削除テストドーナツ")
                        .param("price", "200")
                        .param("stockQuantity", "10"))
                .andExpect(status().is3xxRedirection());
        Long id = jdbc.queryForObject("SELECT id FROM items WHERE name = '削除テストドーナツ'", Long.class);

        mvc.perform(post("/admin/items/" + id + "/delete").session(admin).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/inventory"));

        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM items WHERE id = ?", Integer.class, id);
        assertEquals(0, count);
        mvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("削除テストドーナツ"))));
    }
}
