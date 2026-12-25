package com.example.projet_mission.topographie.application.dto;

/**
 * Ligne extraite par l'OCR, à corriger par l'utilisateur.
 * Tous les champs sont nullables : une valeur illisible reste null
 * et la {@code confiance} est alors basse.
 *
 * @param position "G1", "A" ou "D1" (null si non reconnue)
 * @param confiance confiance minimale sur les cellules de la ligne, entre 0.0 et 1.0
 */
public record LigneExtraiteDto(
        String profil,
        String position,
        Double largeurTotale,
        Double cotePrecedente,
        Double coteLevee,
        double confiance) {
}
