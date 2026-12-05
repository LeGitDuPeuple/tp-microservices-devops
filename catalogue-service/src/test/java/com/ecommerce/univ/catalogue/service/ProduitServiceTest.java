package com.ecommerce.univ.catalogue.service;

import com.ecommerce.univ.catalogue.domain.Produit;
import com.ecommerce.univ.catalogue.dto.ProduitMapper;
import com.ecommerce.univ.catalogue.dto.ProduitRequestDTO;
import com.ecommerce.univ.catalogue.dto.ProduitResponseDTO;
import com.ecommerce.univ.catalogue.exception.ResourceNotFoundException;
import com.ecommerce.univ.catalogue.repository.ProduitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tests unitaires : le repository est simule (mock), aucune base n'est necessaire. */
class ProduitServiceTest {

    private ProduitRepository repository;
    private ProduitService service;

    @BeforeEach
    void setUp() {
        repository = mock(ProduitRepository.class);
        service = new ProduitService(repository, new ProduitMapper());
    }

    @Test
    void getProduitById_retourneLeProduit() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Produit(1L, "Clavier", "USB", 29.9, 10)));

        ProduitResponseDTO dto = service.getProduitById(1L);

        assertEquals("Clavier", dto.getNom());
        assertEquals(29.9, dto.getPrix());
    }

    @Test
    void getProduitById_inconnu_leveResourceNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getProduitById(99L));
    }

    @Test
    void createProduit_enregistreEtRetourneLeDTO() {
        when(repository.save(any(Produit.class))).thenAnswer(inv -> {
            Produit p = inv.getArgument(0);
            p.setId(5L);
            return p;
        });

        ProduitResponseDTO dto = service.createProduit(new ProduitRequestDTO("Souris", "Sans fil", 19.9, 3));

        assertEquals(5L, dto.getId());
        assertEquals("Souris", dto.getNom());
        verify(repository).save(any(Produit.class));
    }

    @Test
    void getAllProduits_convertitTousLesProduits() {
        when(repository.findAll()).thenReturn(List.of(
                new Produit(1L, "A", null, 1.0, 1),
                new Produit(2L, "B", null, 2.0, 2)));

        assertEquals(2, service.getAllProduits().size());
    }

    @Test
    void deleteProduit_inconnu_leveResourceNotFound() {
        when(repository.existsById(42L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.deleteProduit(42L));
        verify(repository, never()).deleteById(any());
    }
}
