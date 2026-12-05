package com.ecommerce.univ.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway : point d'entree unique vers les API metier.
 * Les routes utilisent lb://nom-du-service : l'adresse reelle est resolue via Eureka.
 */
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
