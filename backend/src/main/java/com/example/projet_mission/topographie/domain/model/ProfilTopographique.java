package com.example.projet_mission.topographie.domain.model;

import com.example.projet_mission.topographie.domain.exception.DonneesInvalidesException;

import java.util.Locale;

/**
 * Une ligne de la fiche de contrôle topographique : un point de mesure
 * (position G1 / A / D1) sur un profil en travers (P62, P63...).
 *
 * <p>La validation est faite ici, dans le domaine : impossible de construire
 * un profil incohérent.</p>
 *
 * @param id             identifiant (null avant persistance)
 * @param projetId       projet auquel appartient le profil
 * @param profil         nom du profil, normalisé en majuscules (ex. "P62")
 * @param position       position du point sur le profil
 * @param largeurTotale  largeur totale en mètres (peut être null si non lue)
 * @param cotePrecedente côte précédente en mètres (peut être null)
 * @param coteLevee      côte levée en mètres (peut être null)
 * @param confianceOcr   confiance de l'OCR entre 0.0 et 1.0 (null si saisie manuelle)
 */
public record ProfilTopographique(
        Long id,
        Long projetId,
        String profil,
        PositionProfil position,
        Double largeurTotale,
        Double cotePrecedente,
        Double coteLevee,
        Double confianceOcr) {

    private static final int LONGUEUR_MAX_PROFIL = 20;
    private static final double LARGEUR_MAX = 100.0;

    public ProfilTopographique {
        if (projetId == null) {
            throw new DonneesInvalidesException("Le projet du profil est obligatoire.");
        }
        if (profil == null || profil.isBlank()) {
            throw new DonneesInvalidesException("Le nom du profil est obligatoire.");
        }
        profil = profil.trim().toUpperCase(Locale.ROOT);
        if (profil.length() > LONGUEUR_MAX_PROFIL) {
            throw new DonneesInvalidesException(
                    "Le nom du profil ne peut pas dépasser " + LONGUEUR_MAX_PROFIL + " caractères.");
        }
        if (position == null) {
            throw new DonneesInvalidesException("La position (G1, A, D1) est obligatoire pour le profil " + profil + ".");
        }
        if (largeurTotale != null && (!Double.isFinite(largeurTotale) || largeurTotale <= 0 || largeurTotale > LARGEUR_MAX)) {
            throw new DonneesInvalidesException(
                    "Largeur totale invalide pour le profil " + profil + " : " + largeurTotale);
        }
        verifierCote(cotePrecedente, "précédente", profil);
        verifierCote(coteLevee, "levée", profil);
        if (confianceOcr != null && (!Double.isFinite(confianceOcr) || confianceOcr < 0.0 || confianceOcr > 1.0)) {
            throw new DonneesInvalidesException("La confiance OCR doit être comprise entre 0 et 1.");
        }
    }

    private static void verifierCote(Double cote, String libelle, String profil) {
        if (cote != null && !Double.isFinite(cote)) {
            throw new DonneesInvalidesException("Côte " + libelle + " invalide pour le profil " + profil + ".");
        }
    }

    /** Vrai si la ligne contient toutes les valeurs nécessaires au calcul de cubature. */
    public boolean estExploitablePourCubature() {
        return largeurTotale != null && cotePrecedente != null && coteLevee != null;
    }

    /** Différence signée : côte levée − côte précédente (positive = déblai selon la convention retenue). */
    public double difference() {
        return coteLevee - cotePrecedente;
    }
}
