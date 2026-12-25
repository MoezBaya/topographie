package com.example.projet_mission.topographie.application;

import com.example.projet_mission.topographie.application.dto.LigneExtraiteDto;
import com.example.projet_mission.topographie.domain.model.CelluleOcr;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Tests du parseur qui transforme les cellules OCR brutes en lignes métier. */
class OcrTableParserTest {

    private final OcrTableParser parser = new OcrTableParser();

    private static void ligne(List<CelluleOcr> out, int l, String profil, String pos, String largeur,
                              String prec, String levee, double conf) {
        String[] textes = {profil, pos, largeur, prec, levee};
        for (int c = 0; c < textes.length; c++) {
            out.add(new CelluleOcr(l, c, textes[c], conf));
        }
    }

    @Test
    @DisplayName("Lecture d'un tableau : en-tête ignoré, virgules françaises, profil hérité")
    void tableauComplet() {
        List<CelluleOcr> cellules = new ArrayList<>();
        ligne(cellules, 0, "Profil", "Position", "Largeur Total", "Côte préc.", "Côte levée", 0.99);
        ligne(cellules, 1, "P62", "G1", "5,50", "148,34", "149,59", 0.92);
        ligne(cellules, 2, "", "A", "5,50", "148,40", "149,61", 0.88);
        ligne(cellules, 3, "", "D1", "5,50", "148,30", "149,55", 0.90);

        List<LigneExtraiteDto> lignes = parser.parser(cellules);

        assertThat(lignes).hasSize(3);
        assertThat(lignes.get(0).profil()).isEqualTo("P62");
        assertThat(lignes.get(0).position()).isEqualTo("G1");
        assertThat(lignes.get(0).largeurTotale()).isEqualTo(5.5);
        assertThat(lignes.get(0).cotePrecedente()).isEqualTo(148.34);
        assertThat(lignes.get(0).coteLevee()).isEqualTo(149.59);
        assertThat(lignes.get(1).profil()).isEqualTo("P62");   // hérité
        assertThat(lignes.get(2).position()).isEqualTo("D1");
        assertThat(lignes.get(1).confiance()).isEqualTo(0.88);
    }

    @Test
    @DisplayName("Corrige les confusions OCR courantes dans les nombres et les positions")
    void confusionsOcr() {
        List<CelluleOcr> cellules = new ArrayList<>();
        ligne(cellules, 1, "p63", "GI", "5,5O", "I48,34", "149.S9", 0.8);

        LigneExtraiteDto l = parser.parser(cellules).get(0);

        assertThat(l.profil()).isEqualTo("P63");
        assertThat(l.position()).isEqualTo("G1");
        assertThat(l.largeurTotale()).isEqualTo(5.5);
        assertThat(l.cotePrecedente()).isEqualTo(148.34);
        assertThat(l.coteLevee()).isEqualTo(149.59);
    }

    @Test
    @DisplayName("Une valeur illisible reste nulle et fait tomber la confiance à 0")
    void valeurIllisible() {
        List<CelluleOcr> cellules = new ArrayList<>();
        ligne(cellules, 1, "P62", "A", "5,50", "???", "149,59", 0.9);

        LigneExtraiteDto l = parser.parser(cellules).get(0);

        assertThat(l.cotePrecedente()).isNull();
        assertThat(l.confiance()).isZero();
    }

    @Test
    @DisplayName("Les lignes vides ou sans valeurs lisibles sont écartées")
    void ignoreLignesVides() {
        List<CelluleOcr> cellules = new ArrayList<>();
        ligne(cellules, 1, "", "", "", "", "", 0.0);
        ligne(cellules, 2, "Observations", "", "", "", "", 0.7);

        assertThat(parser.parser(cellules)).isEmpty();
    }

    @Test
    @DisplayName("nombre() : formats courants")
    void formatsDeNombres() {
        assertThat(OcrTableParser.nombre("148,34")).isEqualTo(148.34);
        assertThat(OcrTableParser.nombre(" 5.60 ")).isEqualTo(5.6);
        assertThat(OcrTableParser.nombre("-0,25")).isEqualTo(-0.25);
        assertThat(OcrTableParser.nombre("abc")).isNull();
        assertThat(OcrTableParser.nombre("")).isNull();
    }
}
