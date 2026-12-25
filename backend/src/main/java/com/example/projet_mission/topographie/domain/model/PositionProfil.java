package com.example.projet_mission.topographie.domain.model;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Position du point de mesure sur le profil en travers.
 * G1 = gauche, A = axe, D1 = droite.
 */
public enum PositionProfil {
    G1, A, D1;

    // Tolérance aux confusions classiques de l'OCR manuscrit : G1 lu "GI", "Gl", "G|"...
    private static final Pattern MOTIF_GAUCHE = Pattern.compile("^G[1IL|]?$");
    private static final Pattern MOTIF_DROITE = Pattern.compile("^D[1IL|]?$");
    private static final Pattern MOTIF_AXE = Pattern.compile("^(A|AXE)$");

    /**
     * Convertit un texte issu de l'OCR en position, en étant tolérant sur les erreurs de lecture.
     *
     * @return la position, ou vide si le texte n'est pas reconnaissable
     */
    public static Optional<PositionProfil> depuisTexteOcr(String texte) {
        if (texte == null) {
            return Optional.empty();
        }
        String nettoye = texte.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (MOTIF_GAUCHE.matcher(nettoye).matches()) {
            return Optional.of(G1);
        }
        if (MOTIF_DROITE.matcher(nettoye).matches()) {
            return Optional.of(D1);
        }
        if (MOTIF_AXE.matcher(nettoye).matches()) {
            return Optional.of(A);
        }
        return Optional.empty();
    }
}
