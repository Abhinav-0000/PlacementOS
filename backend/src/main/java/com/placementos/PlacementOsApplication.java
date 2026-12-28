package com.placementos;

import com.placementos.config.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
public class PlacementOsApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlacementOsApplication.class, args);
    }
}
