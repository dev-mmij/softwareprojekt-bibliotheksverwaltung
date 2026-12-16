package com.softwareprojekt.gruppe8.katalog.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Konfiguration für statische Ressourcen, insbesondere für das Bereitstellen von lokal abgelegten Buchcover-Bildern.
 * 
 * @author Marco Mijatovic
 */

@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {

    // Registriert einen ResourceHandler, der Anfragen an "/images/covers/**" auf die entsprechenden Ressourcen unter "classpath:/META-INF/resources/images/covers/" weiterleitet.
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/images/covers/**")
                .addResourceLocations("classpath:/META-INF/resources/images/covers/");
    }
}