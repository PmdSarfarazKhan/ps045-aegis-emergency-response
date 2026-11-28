package com.aegis.response;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.aegis")
public class ResponseServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ResponseServiceApplication.class, args);
    }
}
