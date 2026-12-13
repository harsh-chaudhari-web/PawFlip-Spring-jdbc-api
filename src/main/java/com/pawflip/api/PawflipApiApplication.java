package com.pawflip.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PawflipApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(PawflipApiApplication.class, args);
    }
}
