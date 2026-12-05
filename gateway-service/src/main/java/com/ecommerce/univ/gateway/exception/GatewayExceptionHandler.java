package com.ecommerce.univ.gateway.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sans ce gestionnaire, Spring Cloud Gateway Server MVC renvoie une erreur 500 au client
 * quand le service cible est indisponible, alors que l'erreur interne est un 503.
 * On renvoie donc le bon code (503), au meme format JSON que les services metier.
 */
@RestControllerAdvice
public class GatewayExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayExceptionHandler.class);

    /** Aucune instance du service dans Eureka : "503 Unable to find instance for ...". */
    @ExceptionHandler(HttpServerErrorException.class)
    public ResponseEntity<Map<String, Object>> handleServerError(HttpServerErrorException ex) {
        log.warn("Erreur de routage : {}", ex.getMessage());
        return reponse(ex.getStatusCode(), "Service cible indisponible, veuillez reessayer plus tard");
    }

    /** Instance encore en cache mais injoignable (conteneur arrete, connexion refusee...). */
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<Map<String, Object>> handleResourceAccess(ResourceAccessException ex) {
        log.warn("Service cible injoignable : {}", ex.getMessage());
        return reponse(HttpStatus.SERVICE_UNAVAILABLE, "Service cible injoignable, veuillez reessayer plus tard");
    }

    private ResponseEntity<Map<String, Object>> reponse(HttpStatusCode status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", HttpStatus.valueOf(status.value()).getReasonPhrase());
        body.put("message", message);
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        return ResponseEntity.status(status).body(body);
    }
}
