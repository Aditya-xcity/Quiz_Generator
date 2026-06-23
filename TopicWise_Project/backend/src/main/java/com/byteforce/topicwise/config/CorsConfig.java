package com.byteforce.topicwise.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("*")  // Allow frontend to connect from any origin (e.g. file:// or localhost)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS");
    }
}
