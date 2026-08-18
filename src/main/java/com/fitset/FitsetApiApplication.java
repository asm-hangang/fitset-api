package com.fitset;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FitsetApiApplication {

    static void main(String[] args) {
        SpringApplication.run(FitsetApiApplication.class, args);
    }

}
