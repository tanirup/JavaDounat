package com.example.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 管理者ユーザーをファイルで管理する。
 * ファイル形式: 1行に1人「ユーザーID,パスワード」。# で始まる行と空行は無視する。
 * 行を追加すると登録、行を削除すると削除になる（再起動は不要）。
 * ファイルが無い場合は初期ユーザー admin / donut123 で自動作成する。
 */
@Service
public class AdminUserStore {

    private final Path file;

    public AdminUserStore(@Value("${admin.users.file:./data/admin-users.txt}") String filePath) {
        this.file = Path.of(filePath);
    }

    public synchronized boolean authenticate(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        String stored = loadUsers().get(username.strip());
        return stored != null && stored.equals(password);
    }

    private Map<String, String> loadUsers() {
        ensureFileExists();
        Map<String, String> users = new LinkedHashMap<>();
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String t = line.strip();
                if (t.isEmpty() || t.startsWith("#")) {
                    continue;
                }
                int idx = t.indexOf(',');
                if (idx <= 0) {
                    continue;
                }
                users.put(t.substring(0, idx).strip(), t.substring(idx + 1).strip());
            }
        } catch (IOException e) {
            throw new IllegalStateException("管理者ユーザーファイルを読み込めませんでした: " + file, e);
        }
        return users;
    }

    private void ensureFileExists() {
        if (Files.exists(file)) {
            return;
        }
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.writeString(file, """
                    # 管理者ユーザー一覧（1行に1人: ユーザーID,パスワード）
                    # 行を追加すると登録、行を削除すると削除になります。再起動は不要です。
                    admin,donut123
                    """, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("管理者ユーザーファイルを作成できませんでした: " + file, e);
        }
    }
}
