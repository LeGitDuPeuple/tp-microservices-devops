package com.ecommerce.univ.paiement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


public class PaiementRequestDTO {


    @NotNull(message = "L'identifiant de la commande est obligatoire")
    private Long commandeId;

    @NotBlank(message = "Le mode de paiement est obligatoire (CARTE_BANCAIRE, VIREMENT, PAYPAL, ESPECES)")
    private String modePaiement;

    public PaiementRequestDTO() {}

    public PaiementRequestDTO(Long commandeId, String modePaiement) {
        this.commandeId = commandeId;
        this.modePaiement = modePaiement;
    }

    public Long getCommandeId() { return commandeId; }
    public void setCommandeId(Long commandeId) { this.commandeId = commandeId; }
    public String getModePaiement() { return modePaiement; }
    public void setModePaiement(String modePaiement) { this.modePaiement = modePaiement; }
}
