package com.wellnest.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Browser-la '/uploads/...' nu vara request-a server-la irukara 'uploads' folder-ku redirect pannum
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:uploads/");
    }
}