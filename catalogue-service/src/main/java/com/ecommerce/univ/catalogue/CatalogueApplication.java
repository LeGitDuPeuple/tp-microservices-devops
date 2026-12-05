package com.ecommerce.univ.catalogue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservice catalogue : Gestion des produits.
 * Classe placee a la racine du package : Spring scanne automatiquement
 * les sous-packages (controller, service, domain, repository, dto, ...).
 */
@SpringBootApplication
public class CatalogueApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogueApplication.class, args);
    }
}
