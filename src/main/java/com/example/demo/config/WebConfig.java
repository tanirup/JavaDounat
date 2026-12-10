package com.example.demo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 管理者画面からアップロードされた商品画像（./data/item-images）を配信する
        String location = Path.of("./data/item-images").toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/item-images/**").addResourceLocations(location);
    }
}
