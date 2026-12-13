package com.pawflip.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.format.FormatterRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.pawflip.api.model.Difficulty;
import com.pawflip.api.security.AuthInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        registry.addInterceptor(authInterceptor)
            .addPathPatterns(
                "/api/auth/logout",
                "/api/players/**",
                "/api/games/**"
            );
    }

    /** Allows ?difficulty=easy as well as ?difficulty=EASY. */
    @Override
    public void addFormatters(FormatterRegistry registry) {
        registry.addConverter(String.class, Difficulty.class, Difficulty::fromValue);
    }
}
