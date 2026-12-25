package com.example.projet_mission.topographie.domain.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Résultat d'un calcul de cubature (volumes en m³).
 *
 * @param volumeTotal volume brut remué = déblai + remblai
 * @param volumeNet   bilan = déblai − remblai (positif : excédent de déblai)
 * @param details     détail par segment ; vide dans les listes résumées
 */
public record ResultatCubature(
        Long id,
        Long projetId,
        String nom,
        double volumeDeblai,
        double volumeRemblai,
        double volumeTotal,
        double volumeNet,
        LocalDateTime dateCalcul,
        List<SegmentCubature> details) {

    public ResultatCubature {
        details = details == null ? List.of() : List.copyOf(details);
    }
}
