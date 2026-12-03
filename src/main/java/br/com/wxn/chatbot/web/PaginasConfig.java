package br.com.wxn.chatbot.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Endereços curtos para as telas. O chat abre em "/" (index.html) e a tela
 * "Casos escalados" abre direto em /casos-escalados, sem login e sem menu lateral.
 */
@Configuration
public class PaginasConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/casos-escalados").setViewName("forward:/casos-escalados.html");
    }
}
