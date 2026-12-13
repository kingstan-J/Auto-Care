package com.autocare;

import com.autocare.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class AutoCareApplication {

    public static void main(String[] args) {
        SpringApplication.run(AutoCareApplication.class, args);
    }
}
