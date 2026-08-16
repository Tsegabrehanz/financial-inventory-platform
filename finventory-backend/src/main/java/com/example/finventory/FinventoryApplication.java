package com.example.finventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * FinventoryApplication
 *
 * <p><b>Responsibility:</b> the Spring Boot entry point. Nothing else lives
 * here - all real wiring happens through component scanning and the
 * {@code config}/{@code security} packages.</p>
 */
@SpringBootApplication
public class FinventoryApplication {
    public static void main(String[] args) {
        SpringApplication.run(FinventoryApplication.class, args);
    }
}
