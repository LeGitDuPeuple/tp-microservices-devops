package com.ecommerce.univ.paiement;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test structurel (repris du projet initial) : ne demarre ni Eureka, ni PostgreSQL, ni le Config Server. */
class PaiementApplicationTests {

    @Test
    void estUneApplicationSpringBoot() {
        assertNotNull(PaiementApplication.class.getAnnotation(SpringBootApplication.class));
    }

    @Test
    void possedeUneMethodeMainStatique() throws Exception {
        Method main = PaiementApplication.class.getMethod("main", String[].class);
        assertTrue(Modifier.isStatic(main.getModifiers()));
    }
}
