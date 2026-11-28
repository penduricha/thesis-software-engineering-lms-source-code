package com.example.backend_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BackendServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendServiceApplication.class, args);
        /*
             Du lieu mau (course, lecturer, bank cau hoi...) duoc nap tu dong boi
             com.example.backend_service.data_init.DataInitializer sau khi service khoi dong.
             Neu chua co du lieu thi import cac script trong script-sql-thesis theo step-import.txt.
         */
    }
}
