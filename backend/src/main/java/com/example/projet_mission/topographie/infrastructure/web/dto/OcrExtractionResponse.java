package com.example.projet_mission.topographie.infrastructure.web.dto;

import com.example.projet_mission.topographie.application.dto.LigneExtraiteDto;

import java.util.List;

/** Réponse de {@code POST /v1/api/topographie/ocr}. */
public record OcrExtractionResponse(
        List<LigneExtraiteDto> lignes,
        int nombreLignes,
        String avertissement) {

    private static final String AVERTISSEMENT =
            "Lecture automatique d'une écriture manuscrite : les valeurs peuvent être erronées. "
                    + "Une vérification et une correction manuelles sont obligatoires avant validation.";

    public static OcrExtractionResponse de(List<LigneExtraiteDto> lignes) {
        return new OcrExtractionResponse(lignes, lignes.size(), AVERTISSEMENT);
    }
}
