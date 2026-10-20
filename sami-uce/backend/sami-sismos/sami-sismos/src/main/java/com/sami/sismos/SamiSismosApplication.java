package com.sami.sismos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SamiSismosApplication {

    public static void main(String[] args) {
        SpringApplication.run(SamiSismosApplication.class, args);
    }
}
