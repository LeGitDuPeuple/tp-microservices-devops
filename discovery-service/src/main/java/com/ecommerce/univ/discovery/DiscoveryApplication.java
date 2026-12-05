package com.ecommerce.univ.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Serveur de découverte (annuaire des services).
 * Chaque microservice s'y enregistre sous un nom logique (ex. catalogue-service),
 * ce qui permet aux autres de le trouver sans connaître son adresse IP.
 */
@SpringBootApplication
@EnableEurekaServer
public class DiscoveryApplication {

    public static void main(String[] args) {
        SpringApplication.run(DiscoveryApplication.class, args);
    }
}
