package com.timetable_api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class SpaForwardingConfig implements WebMvcConfigurer {
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/dashboard").setViewName("forward:/index.html");
        registry.addViewController("/academic").setViewName("forward:/index.html");
        registry.addViewController("/faculty").setViewName("forward:/index.html");
        registry.addViewController("/rooms-labs").setViewName("forward:/index.html");
        registry.addViewController("/availability").setViewName("forward:/index.html");
        registry.addViewController("/scheduling").setViewName("forward:/index.html");
        registry.addViewController("/ai-assistant").setViewName("forward:/index.html");
        registry.addViewController("/conflicts").setViewName("forward:/index.html");
        registry.addViewController("/analytics").setViewName("forward:/index.html");
        registry.addViewController("/reports").setViewName("forward:/index.html");
        registry.addViewController("/settings").setViewName("forward:/index.html");
    }
}
