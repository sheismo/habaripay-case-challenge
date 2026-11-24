package com.habaripay.psp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PspApplication {

    public static void main(String[] args) {
        SpringApplication.run(PspApplication.class, args);
    }
}
