package com.example.projet_mission.topographie.infrastructure.web.dto;

import com.example.projet_mission.topographie.application.dto.CubatureDto;

/** Réponse de calcul / consultation d'une cubature, avec rappel de l'hypothèse géométrique. */
public record CubatureResponse(CubatureDto cubature, String hypothese) {

    private static final String HYPOTHESE =
            "Calcul par la méthode des sections (moyenne des aires) avec sections rectangulaires : "
                    + "S = largeur × épaisseur moyenne ; différence > 0 (côte levée > côte précédente) = déblai. "
                    + "À confirmer avec la géométrie réelle des sections.";

    public static CubatureResponse de(CubatureDto cubature) {
        return new CubatureResponse(cubature, HYPOTHESE);
    }
}
