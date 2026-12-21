package com.commercehub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableCaching
@EnableScheduling
public class CommerceHubApplication {
    public static void main(String[] args) {
        SpringApplication.run(CommerceHubApplication.class, args);
    }
}
