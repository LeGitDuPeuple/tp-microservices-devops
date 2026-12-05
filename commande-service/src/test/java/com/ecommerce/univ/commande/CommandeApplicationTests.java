package com.ecommerce.univ.commande;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Test structurel (repris du projet initial) : ne demarre ni Eureka, ni PostgreSQL, ni le Config Server. */
class CommandeApplicationTests {

    @Test
    void estUneApplicationSpringBoot() {
        assertNotNull(CommandeApplication.class.getAnnotation(SpringBootApplication.class));
    }

    @Test
    void possedeUneMethodeMainStatique() throws Exception {
        Method main = CommandeApplication.class.getMethod("main", String[].class);
        assertTrue(Modifier.isStatic(main.getModifiers()));
    }
}
