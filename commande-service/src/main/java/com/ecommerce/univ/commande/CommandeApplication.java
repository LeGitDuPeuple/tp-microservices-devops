package com.ecommerce.univ.commande;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microservice commande : Gestion des commandes (appelle catalogue-service via OpenFeign).
 * Classe placee a la racine du package : Spring scanne automatiquement
 * les sous-packages (controller, service, domain, repository, dto, ...).
 */
@SpringBootApplication
@EnableFeignClients
public class CommandeApplication {

    public static void main(String[] args) {
        SpringApplication.run(CommandeApplication.class, args);
    }
}
