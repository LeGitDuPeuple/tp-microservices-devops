package com.ecommerce.univ.paiement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microservice paiement : Gestion des paiements (appelle commande-service via OpenFeign).
 * Classe placee a la racine du package : Spring scanne automatiquement
 * les sous-packages (controller, service, domain, repository, dto, ...).
 */
@SpringBootApplication
@EnableFeignClients
public class PaiementApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaiementApplication.class, args);
    }
}
