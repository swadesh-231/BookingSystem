package com;

import com.config.EnvConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BookingSystemApplication {

    public static void main(String[] args) {
        EnvConfig.load();
        SpringApplication.run(BookingSystemApplication.class, args);
    }

}
