package com.travelpath.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final Logger logger = LoggerFactory.getLogger(WebConfig.class);

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:3000") // 修改为新的前端端口
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 静态图片资源映射
        registry.addResourceHandler("/api/images/**")
                .addResourceLocations("classpath:/images/")
                .setCachePeriod(0); // 禁用缓存，便于调试

        // 用户上传的图片资源映射
        registry.addResourceHandler("/api/uploads/**")
                .addResourceLocations("file:./backend/src/main/resources/static/uploads/")
                .setCachePeriod(0);
        
        // 添加直接访问uploads路径的映射
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:./backend/src/main/resources/static/uploads/")
                .setCachePeriod(0);

        logger.info("已配置资源映射: /api/images/** -> classpath:/images/");
        logger.info("已配置资源映射: /api/uploads/** -> file:./backend/src/main/resources/static/uploads/");
        logger.info("已配置资源映射: /uploads/** -> file:./backend/src/main/resources/static/uploads/");
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // 添加一个访问初始化工具的路径
        registry.addViewController("/admin/init").setViewName("init-data");
        // 添加评分测试工具路径
        registry.addViewController("/test/rating").setViewName("test-rating");
        registry.addViewController("/help/login").setViewName("login-help");
        registry.addViewController("/test/frontend").setViewName("test-frontend");
        registry.addViewController("/test/rating-count").setViewName("test-rating-count");

        logger.info("已配置视图控制器: /admin/init -> init-data");
        logger.info("已配置视图控制器: /test/rating -> test-rating");
        logger.info("已配置视图控制器: /help/login -> login-help");
        logger.info("已配置视图控制器: /test/frontend -> test-frontend");
        logger.info("已配置视图控制器: /test/rating-count -> test-rating-count");
    }
}