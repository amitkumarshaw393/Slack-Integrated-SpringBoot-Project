package com.example.osvscanner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OsvSlackScannerRestApplication {
    public static void main(String[] args) {
        SpringApplication.run(OsvSlackScannerRestApplication.class, args);
    }
}
