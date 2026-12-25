package com.example.projet_mission.topographie.domain.port;

import com.example.projet_mission.topographie.domain.model.CelluleOcr;

import java.util.List;

/**
 * Port de sortie : extraction OCR des cellules d'un tableau photographié.
 * L'implémentation (service Python) est dans la couche infrastructure.
 */
public interface OcrPort {

    /**
     * @param image       contenu binaire de l'image (JPEG ou PNG)
     * @param contentType type MIME de l'image
     * @return les cellules lues, avec leur position dans la grille
     */
    List<CelluleOcr> extraireTableau(byte[] image, String contentType);
}
