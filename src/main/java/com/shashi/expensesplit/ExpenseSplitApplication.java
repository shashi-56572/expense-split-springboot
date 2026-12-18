package com.shashi.expensesplit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * This is the entry point of the app.
 * @SpringBootApplication = @Configuration + @EnableAutoConfiguration + @ComponentScan
 * In short: Spring scans every class itself and sets up what is needed (Tomcat, JPA, Jackson).
 */
@SpringBootApplication
public class ExpenseSplitApplication {

    public static void main(String[] args) {
        // main() is where the whole Spring application starts
        SpringApplication.run(ExpenseSplitApplication.class, args);
    }
}
