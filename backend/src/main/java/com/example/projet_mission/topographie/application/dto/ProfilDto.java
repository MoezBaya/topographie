package com.example.projet_mission.topographie.application.dto;

import com.example.projet_mission.topographie.domain.model.PositionProfil;
import com.example.projet_mission.topographie.domain.model.ProfilTopographique;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Profil tel qu'échangé avec le client (après correction manuelle).
 * Le projet est porté par la requête englobante, pas par chaque ligne.
 */
public record ProfilDto(
        Long id,
        @NotBlank(message = "Le profil est obligatoire") @Size(max = 20) String profil,
        @NotNull(message = "La position (G1, A, D1) est obligatoire") PositionProfil position,
        @DecimalMin(value = "0.0", inclusive = false, message = "La largeur doit être positive") Double largeurTotale,
        Double cotePrecedente,
        Double coteLevee,
        @DecimalMin("0.0") @DecimalMax("1.0") Double confianceOcr) {

    /** Convertit en objet du domaine (la validation métier s'y applique). */
    public ProfilTopographique versDomaine(Long projetId) {
        return new ProfilTopographique(id, projetId, profil, position,
                largeurTotale, cotePrecedente, coteLevee, confianceOcr);
    }

    public static ProfilDto depuisDomaine(ProfilTopographique p) {
        return new ProfilDto(p.id(), p.profil(), p.position(),
                p.largeurTotale(), p.cotePrecedente(), p.coteLevee(), p.confianceOcr());
    }
}
