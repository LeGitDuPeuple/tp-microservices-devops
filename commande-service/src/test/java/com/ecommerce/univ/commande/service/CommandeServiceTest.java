package com.ecommerce.univ.commande.service;

import com.ecommerce.univ.commande.client.CatalogueClient;
import com.ecommerce.univ.commande.domain.Commande;
import com.ecommerce.univ.commande.dto.*;
import com.ecommerce.univ.commande.exception.ResourceNotFoundException;
import com.ecommerce.univ.commande.repository.CommandeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires : le client Feign vers catalogue-service est simule (mock). */
class CommandeServiceTest {

    private CommandeRepository repository;
    private CatalogueClient catalogueClient;
    private CommandeService service;

    @BeforeEach
    void setUp() {
        repository = mock(CommandeRepository.class);
        catalogueClient = mock(CatalogueClient.class);
        service = new CommandeService(repository, new CommandeMapper(), catalogueClient);
        when(repository.save(any(Commande.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createCommande_calculeLeMontantTotalAvecLesPrixDuCatalogue() {
        when(catalogueClient.getProduitById(1L)).thenReturn(new ProduitDTO(1L, "Clavier", null, 30.0, 10));
        when(catalogueClient.getProduitById(2L)).thenReturn(new ProduitDTO(2L, "Souris", null, 10.0, 5));

        CommandeRequestDTO request = new CommandeRequestDTO(List.of(
                new LigneCommandeRequestDTO(1L, 2),
                new LigneCommandeRequestDTO(2L, 3)));

        CommandeResponseDTO dto = service.createCommande(request);

        assertEquals(90.0, dto.getMontantTotal());      // 2 x 30 + 3 x 10
        assertEquals("EN_ATTENTE", dto.getStatut());
        assertEquals(2, dto.getLignes().size());
        assertEquals("Clavier", dto.getLignes().get(0).getProduitNom()); // copie locale du nom
        verify(catalogueClient, times(2)).getProduitById(any());
    }

    @Test
    void getCommandeById_inconnue_leveResourceNotFound() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getCommandeById(7L));
    }

    @Test
    void updateStatut_changeLeStatut() {
        Commande commande = new Commande();
        commande.setId(1L);
        commande.setStatut(Commande.StatutCommande.EN_ATTENTE);
        commande.setMontantTotal(10.0);
        when(repository.findById(1L)).thenReturn(Optional.of(commande));

        CommandeResponseDTO dto = service.updateStatut(1L, "CONFIRMEE");

        assertEquals("CONFIRMEE", dto.getStatut());
    }

    @Test
    void updateStatut_statutInvalide_leveIllegalArgument() {
        Commande commande = new Commande();
        commande.setId(1L);
        commande.setStatut(Commande.StatutCommande.EN_ATTENTE);
        when(repository.findById(1L)).thenReturn(Optional.of(commande));

        assertThrows(IllegalArgumentException.class, () -> service.updateStatut(1L, "INCONNU"));
    }
}
