package ru.vtb.apitest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class VtbApiTestApplication {

    public static void main(String[] args) {
        SpringApplication.run(VtbApiTestApplication.class, args);
    }
}
