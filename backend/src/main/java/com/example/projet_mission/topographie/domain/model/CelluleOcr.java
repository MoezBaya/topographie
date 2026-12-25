package com.example.projet_mission.topographie.domain.model;

/**
 * Cellule brute renvoyée par l'OCR, positionnée dans la grille du tableau.
 *
 * @param ligne     indice de ligne (0 = première ligne du tableau, en-tête compris)
 * @param colonne   indice de colonne (0 = Profil, 1 = Position, 2 = Largeur...)
 * @param texte     texte lu (peut être vide)
 * @param confiance confiance de lecture entre 0.0 et 1.0
 */
public record CelluleOcr(Integer ligne, Integer colonne, String texte, Double confiance) {
}
