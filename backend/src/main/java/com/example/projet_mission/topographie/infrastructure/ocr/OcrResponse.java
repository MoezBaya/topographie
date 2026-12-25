package com.example.projet_mission.topographie.infrastructure.ocr;

/**
 * Cellule telle que renvoyée par le service Python ({@code POST /ocr/table}).
 *
 * @param cellule  rectangle de la cellule dans l'image (pixels)
 * @param colonne  indice de colonne dans la grille détectée
 */
public record OcrResponse(Boite cellule, String texte, Double confiance, Integer ligne, Integer colonne) {

    public record Boite(int x, int y, int w, int h) {
    }
}
