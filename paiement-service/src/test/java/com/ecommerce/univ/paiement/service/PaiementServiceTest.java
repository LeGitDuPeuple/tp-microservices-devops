package com.ecommerce.univ.paiement.service;

import com.ecommerce.univ.paiement.client.CommandeClient;
import com.ecommerce.univ.paiement.domain.Paiement;
import com.ecommerce.univ.paiement.dto.CommandeDTO;
import com.ecommerce.univ.paiement.dto.PaiementMapper;
import com.ecommerce.univ.paiement.dto.PaiementRequestDTO;
import com.ecommerce.univ.paiement.dto.PaiementResponseDTO;
import com.ecommerce.univ.paiement.exception.ResourceNotFoundException;
import com.ecommerce.univ.paiement.repository.PaiementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires : le client Feign vers commande-service est simule (mock). */
class PaiementServiceTest {

    private PaiementRepository repository;
    private CommandeClient commandeClient;
    private PaiementService service;

    @BeforeEach
    void setUp() {
        repository = mock(PaiementRepository.class);
        commandeClient = mock(CommandeClient.class);
        service = new PaiementService(repository, new PaiementMapper(), commandeClient);
    }

    @Test
    void createPaiement_reprendLeMontantDeLaCommande() {
        when(commandeClient.getCommandeById(3L))
                .thenReturn(new CommandeDTO(3L, LocalDateTime.now(), "EN_ATTENTE", 120.0));
        when(repository.save(any(Paiement.class))).thenAnswer(inv -> inv.getArgument(0));

        PaiementResponseDTO dto = service.createPaiement(new PaiementRequestDTO(3L, "CARTE_BANCAIRE"));

        assertEquals(3L, dto.getCommandeId());
        assertEquals(120.0, dto.getMontant());
        assertEquals("ACCEPTE", dto.getStatut());
    }

    @Test
    void createPaiement_modeInvalide_leveIllegalArgument() {
        when(commandeClient.getCommandeById(3L))
                .thenReturn(new CommandeDTO(3L, LocalDateTime.now(), "EN_ATTENTE", 120.0));

        assertThrows(IllegalArgumentException.class,
                () -> service.createPaiement(new PaiementRequestDTO(3L, "BITCOIN")));
        verify(repository, never()).save(any());
    }

    @Test
    void getPaiementById_inconnu_leveResourceNotFound() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getPaiementById(9L));
    }
}
