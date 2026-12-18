package com.shashi.expensesplit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ye app ka entry point hai.
 * @SpringBootApplication = @Configuration + @EnableAutoConfiguration + @ComponentScan
 * Matlab: Spring khud saari classes scan karega aur zaroori setup (Tomcat, JPA, Jackson) bana dega.
 */
@SpringBootApplication
public class ExpenseSplitApplication {

    public static void main(String[] args) {
        // main() se hi poori Spring application start hoti hai
        SpringApplication.run(ExpenseSplitApplication.class, args);
    }
}
