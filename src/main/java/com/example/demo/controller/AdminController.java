package com.example.demo.controller;

import com.example.demo.model.Item;
import com.example.demo.repository.AdminRepository;
import com.example.demo.repository.ItemRepository;
import com.example.demo.repository.OrderHistoryRepository;
import com.example.demo.repository.StockOrderRepository;
import com.example.demo.service.AdminUserStore;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import java.util.List;

@Controller
public class AdminController {

    public static final String ADMIN_SESSION_KEY = "loggedInAdmin";
    public static final String REDIRECT_AFTER_LOGIN_KEY = "redirectAfterAdminLogin";
    private static final int LOW_STOCK_THRESHOLD = 10;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired(required = false)
    private AdminRepository adminRepository;

    @Autowired
    private OrderHistoryRepository orderHistoryRepository;

    @Autowired
    private StockOrderRepository stockOrderRepository;

    @Autowired
    private AdminUserStore adminUserStore;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public static final List<String> ALLERGEN_OPTIONS =
            List.of("小麦", "卵", "乳成分", "大豆", "落花生", "えび", "かに", "くるみ", "そば", "アーモンド");

    @GetMapping("/admin/login")
    public String adminLoginPage(HttpSession session) {
        if (session.getAttribute(ADMIN_SESSION_KEY) != null) {
            return "redirect:/admin/dashboard";
        }
        return "admin/login";
    }

    @PostMapping("/admin/login")
    public String adminLogin(@RequestParam(required = false) String username,
                             @RequestParam(required = false) String password,
                             HttpSession session,
                             RedirectAttributes redirectAttributes) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "ユーザー名とパスワードを入力してください。");
            redirectAttributes.addFlashAttribute("error", "ユーザー名とパスワードを入力してください。");
            return "redirect:/admin/login";
        }

        if (!adminUserStore.authenticate(username, password)) {
            redirectAttributes.addFlashAttribute("errorMessage", "ユーザーIDまたはパスワードが違います。");
            redirectAttributes.addFlashAttribute("error", "ユーザーIDまたはパスワードが違います。");
            return "redirect:/admin/login";
        }

        session.setAttribute(ADMIN_SESSION_KEY, username);
        session.removeAttribute(REDIRECT_AFTER_LOGIN_KEY);

        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/logout")
    public String adminLogout(HttpSession session) {
        session.removeAttribute(ADMIN_SESSION_KEY);
        session.removeAttribute(REDIRECT_AFTER_LOGIN_KEY);
        return "redirect:/admin/login";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(HttpSession session, Model model) {
        if (session.getAttribute(ADMIN_SESSION_KEY) == null) {
            session.setAttribute(REDIRECT_AFTER_LOGIN_KEY, "/admin/dashboard");
            return "redirect:/admin/login";
        }

        List<Item> items = itemRepository.findAll();
        long lowStockCount = items.stream()
                .filter(i -> i.getStockQuantity() != null && i.getStockQuantity() <= LOW_STOCK_THRESHOLD)
                .count();

        model.addAttribute("items", items);
        model.addAttribute("lowStockCount", lowStockCount);
        model.addAttribute("orderCount", orderHistoryRepository.count());
        model.addAttribute("stockOrderCount", stockOrderRepository.count());
        return "admin/dashboard";
    }

    @GetMapping("/admin/items/new")
    public String adminItemNewPage(HttpSession session, Model model) {
        if (session.getAttribute(ADMIN_SESSION_KEY) == null) {
            session.setAttribute(REDIRECT_AFTER_LOGIN_KEY, "/admin/items/new");
            return "redirect:/admin/login";
        }
        model.addAttribute("allergenOptions", ALLERGEN_OPTIONS);
        return "admin/item-new";
    }

    @PostMapping("/admin/items/new")
    public String adminItemCreate(@RequestParam(required = false) String name,
                                  @RequestParam(required = false) Integer price,
                                  @RequestParam(required = false) Integer stockQuantity,
                                  @RequestParam(required = false) String description,
                                  @RequestParam(required = false) Boolean recommended,
                                  @RequestParam(required = false) List<String> allergens,
                                  @RequestParam(required = false) String allergenFreeText,
                                  @RequestParam(required = false) MultipartFile image,
                                  HttpSession session,
                                  RedirectAttributes redirectAttributes) {
        if (session.getAttribute(ADMIN_SESSION_KEY) == null) {
            return "redirect:/admin/login";
        }
        if (name == null || name.isBlank() || price == null || price < 0) {
            redirectAttributes.addFlashAttribute("errorMessage", "商品名と価格（0円以上）を入力してください。");
            return "redirect:/admin/items/new";
        }

        Item item = new Item();
        item.setName(name.strip());
        item.setDescription(description == null ? "" : description.strip());
        item.setPrice(price);
        item.setStockQuantity(stockQuantity == null || stockQuantity < 0 ? 0 : stockQuantity);
        item.setIsRecommended(Boolean.TRUE.equals(recommended) ? 1 : 0);
        item.setAllergenInfoVerified(true);
        item.setIsActive(1);
        item.setImageUrl(saveItemImage(image));
        Item saved = itemRepository.save(item);

        List<String> names = new ArrayList<>();
        if (allergens != null) {
            names.addAll(allergens);
        }
        if (allergenFreeText != null && !allergenFreeText.isBlank()) {
            for (String part : allergenFreeText.split("[、,，]")) {
                String t = part.strip();
                if (!t.isEmpty() && !names.contains(t)) {
                    names.add(t);
                }
            }
        }
        for (String allergenName : names) {
            jdbcTemplate.update("INSERT INTO allergens (name) SELECT ? WHERE NOT EXISTS (SELECT 1 FROM allergens WHERE name = ?)",
                    allergenName, allergenName);
            Long allergenId = jdbcTemplate.queryForObject("SELECT id FROM allergens WHERE name = ?", Long.class, allergenName);
            Integer linked = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM item_allergens WHERE item_id = ? AND allergen_id = ?", Integer.class, saved.getId(), allergenId);
            if (linked == null || linked == 0) {
                jdbcTemplate.update("INSERT INTO item_allergens (item_id, allergen_id) VALUES (?, ?)", saved.getId(), allergenId);
            }
        }

        redirectAttributes.addFlashAttribute("successMessage", "商品「" + saved.getName() + "」を追加しました。");
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/admin/items/{id}/delete")
    public String adminItemDelete(@org.springframework.web.bind.annotation.PathVariable Long id,
                                  HttpSession session,
                                  RedirectAttributes redirectAttributes) {
        if (session.getAttribute(ADMIN_SESSION_KEY) == null) {
            return "redirect:/admin/login";
        }
        var itemOpt = itemRepository.findById(id);
        if (itemOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "商品が見つかりませんでした。");
            return "redirect:/admin/inventory";
        }
        Item item = itemOpt.get();
        jdbcTemplate.update("DELETE FROM item_allergens WHERE item_id = ?", id);
        // アップロード済み写真があればファイルも消す
        if (item.getImageUrl() != null && item.getImageUrl().startsWith("/item-images/")) {
            try {
                Files.deleteIfExists(Path.of("./data/item-images")
                        .resolve(item.getImageUrl().substring("/item-images/".length())));
            } catch (IOException ignored) {
                // ファイル削除に失敗しても商品の削除は続行する
            }
        }
        itemRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("successMessage", "商品「" + item.getName() + "」を削除しました。");
        return "redirect:/admin/inventory";
    }

    @PostMapping("/admin/items/{id}/visibility")
    public String adminItemVisibility(@org.springframework.web.bind.annotation.PathVariable Long id,
                                      HttpSession session,
                                      RedirectAttributes redirectAttributes) {
        if (session.getAttribute(ADMIN_SESSION_KEY) == null) {
            return "redirect:/admin/login";
        }
        var itemOpt = itemRepository.findById(id);
        if (itemOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "商品が見つかりませんでした。");
            return "redirect:/admin/inventory";
        }
        Item item = itemOpt.get();
        boolean toPublic = !item.isPubliclyVisible();
        item.setIsActive(toPublic ? 1 : 0);
        itemRepository.save(item);
        redirectAttributes.addFlashAttribute("successMessage",
                "商品「" + item.getName() + "」を" + (toPublic ? "公開" : "非公開") + "にしました。");
        return "redirect:/admin/inventory";
    }

    private String saveItemImage(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            return "/images/honey_glazed_donut.png";
        }
        String original = image.getOriginalFilename() == null ? "" : image.getOriginalFilename();
        String ext = ".png";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            String candidate = original.substring(dot).toLowerCase();
            if (List.of(".png", ".jpg", ".jpeg", ".gif", ".webp").contains(candidate)) {
                ext = candidate;
            }
        }
        String filename = UUID.randomUUID() + ext;
        try {
            Path dir = Path.of("./data/item-images").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            image.transferTo(dir.resolve(filename).toFile());
        } catch (IOException e) {
            throw new IllegalStateException("商品画像の保存に失敗しました。", e);
        }
        return "/item-images/" + filename;
    }

    @GetMapping("/admin/history")
    public String adminHistoryPage(HttpSession session, Model model) {
        if (session.getAttribute(ADMIN_SESSION_KEY) == null) {
            session.setAttribute(REDIRECT_AFTER_LOGIN_KEY, "/admin/history");
            return "redirect:/admin/login";
        }

        model.addAttribute("orderHistory", orderHistoryRepository.findAllByOrderByIdDesc());
        model.addAttribute("stockOrderHistory", stockOrderRepository.findAllByOrderByIdDesc());
        return "admin/history";
    }
    @GetMapping("/admin/orders")
    public String adminOrderHistoryPage(HttpSession session, Model model) {
        if (session.getAttribute(ADMIN_SESSION_KEY) == null) {
            session.setAttribute(REDIRECT_AFTER_LOGIN_KEY, "/admin/orders");
            return "redirect:/admin/login";
        }

        model.addAttribute("orderHistory", orderHistoryRepository.findAllByOrderByIdDesc());
        return "admin/orders";
    }

    @GetMapping("/admin/stock-orders")
    public String adminStockOrderHistoryPage(HttpSession session, Model model) {
        if (session.getAttribute(ADMIN_SESSION_KEY) == null) {
            session.setAttribute(REDIRECT_AFTER_LOGIN_KEY, "/admin/stock-orders");
            return "redirect:/admin/login";
        }

        model.addAttribute("stockOrderHistory", stockOrderRepository.findAllByOrderByIdDesc());
        return "admin/stock-orders";
    }
}