package com.threads.backend.config;

import java.util.concurrent.TimeUnit;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.threads.backend.service.ProductImageStorageService;

// Serves uploaded product images at /uploads/products/**.
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ProductImageStorageService imageStorageService;

    public WebConfig(ProductImageStorageService imageStorageService) {
        this.imageStorageService = imageStorageService;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        // Image file names are random and never reused, so they can be cached for a long time.
        registry.addResourceHandler("/uploads/products/**")
                .addResourceLocations(
                        imageStorageService.getStorageDirectory().toUri().toString())
                .setCacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic());
    }
}
