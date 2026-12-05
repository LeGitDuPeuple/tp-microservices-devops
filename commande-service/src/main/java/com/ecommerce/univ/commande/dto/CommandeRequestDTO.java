package com.ecommerce.univ.commande.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class CommandeRequestDTO {

    @NotEmpty(message = "Une commande doit contenir au moins une ligne")
    private List<@Valid LigneCommandeRequestDTO> lignes;

    public CommandeRequestDTO() {}

    public CommandeRequestDTO(List<LigneCommandeRequestDTO> lignes) {
        this.lignes = lignes;
    }

    public List<LigneCommandeRequestDTO> getLignes() { return lignes; }
    public void setLignes(List<LigneCommandeRequestDTO> lignes) { this.lignes = lignes; }
}
