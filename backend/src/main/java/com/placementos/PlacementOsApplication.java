package com.placementos;

import com.placementos.config.JwtProperties;
import com.placementos.config.RevisionProperties;
import com.placementos.config.StorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({JwtProperties.class, RevisionProperties.class, StorageProperties.class})
public class PlacementOsApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlacementOsApplication.class, args);
    }
}
