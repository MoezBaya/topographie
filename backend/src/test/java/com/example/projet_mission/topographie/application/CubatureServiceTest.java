package com.example.projet_mission.topographie.application;

import com.example.projet_mission.topographie.application.command.CalculerCubatureCommand;
import com.example.projet_mission.topographie.domain.exception.DonneesInvalidesException;
import com.example.projet_mission.topographie.domain.model.PositionProfil;
import com.example.projet_mission.topographie.domain.model.ProfilTopographique;
import com.example.projet_mission.topographie.domain.model.ResultatCubature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.data.Offset.offset;

/** Tests unitaires du calcul de cubature (aucun contexte Spring nécessaire). */
class CubatureServiceTest {

    private static final long PROJET = 1L;
    private final CubatureService service = new CubatureService();

    // ------------------------------------------------------------- utilitaires

    private static ProfilTopographique ligne(String profil, PositionProfil pos, Double largeur, Double prec, Double levee) {
        return new ProfilTopographique(null, PROJET, profil, pos, largeur, prec, levee, 0.9);
    }

    /** Un profil dont les 3 points (G1, A, D1) ont la même épaisseur signée. */
    private static List<ProfilTopographique> profilUniforme(String nom, double largeur, double epaisseurSignee) {
        double prec = 148.0;
        double levee = prec + epaisseurSignee;
        return List.of(
                ligne(nom, PositionProfil.G1, largeur, prec, levee),
                ligne(nom, PositionProfil.A, largeur, prec, levee),
                ligne(nom, PositionProfil.D1, largeur, prec, levee));
    }

    private static List<ProfilTopographique> concat(List<ProfilTopographique>... groupes) {
        List<ProfilTopographique> tout = new ArrayList<>();
        for (List<ProfilTopographique> g : groupes) {
            tout.addAll(g);
        }
        return tout;
    }

    private ResultatCubature calculer(List<ProfilTopographique> profils, Double... distances) {
        return service.calculer(new CalculerCubatureCommand(PROJET, "test", profils, List.of(distances)));
    }

    // ----------------------------------------------------------------- calculs

    @Test
    @DisplayName("Déblai simple : sections 5 m² et 10 m², distance 20 m → 150 m³")
    void deblaiSimple() {
        // S1 = 5.0 × 1 = 5 ; S2 = 5.0 × 2 = 10 ; V = (5+10)/2 × 20 = 150
        ResultatCubature r = calculer(
                concat(profilUniforme("P62", 5.0, 1.0), profilUniforme("P63", 5.0, 2.0)), 20.0);

        assertThat(r.volumeDeblai()).isEqualTo(150.0);
        assertThat(r.volumeRemblai()).isZero();
        assertThat(r.volumeTotal()).isEqualTo(150.0);
        assertThat(r.volumeNet()).isEqualTo(150.0);
        assertThat(r.details()).hasSize(1);
        assertThat(r.details().get(0).profilDebut()).isEqualTo("P62");
        assertThat(r.details().get(0).profilFin()).isEqualTo("P63");
        assertThat(r.details().get(0).surfaceDeblaiDebut()).isEqualTo(5.0);
        assertThat(r.details().get(0).surfaceDeblaiFin()).isEqualTo(10.0);
    }

    @Test
    @DisplayName("Remblai simple : côte levée inférieure à la côte précédente")
    void remblaiSimple() {
        ResultatCubature r = calculer(
                concat(profilUniforme("P62", 5.0, -1.0), profilUniforme("P63", 5.0, -2.0)), 20.0);

        assertThat(r.volumeDeblai()).isZero();
        assertThat(r.volumeRemblai()).isEqualTo(150.0);
        assertThat(r.volumeTotal()).isEqualTo(150.0);
        assertThat(r.volumeNet()).isEqualTo(-150.0);
    }

    @Test
    @DisplayName("Section mixte : déblai et remblai calculés séparément (pas de compensation)")
    void sectionMixte() {
        // P63 : G1 +3, A -1, D1 -2 → déblai moyen = 1, remblai moyen = 1 ; largeur 5 → 5 m² chacun
        List<ProfilTopographique> p63 = List.of(
                ligne("P63", PositionProfil.G1, 5.0, 148.0, 151.0),
                ligne("P63", PositionProfil.A, 5.0, 148.0, 147.0),
                ligne("P63", PositionProfil.D1, 5.0, 148.0, 146.0));
        ResultatCubature r = calculer(concat(profilUniforme("P62", 5.0, 1.0), p63), 10.0);

        // Déblai : (5 + 5)/2 × 10 = 50 ; Remblai : (0 + 5)/2 × 10 = 25
        assertThat(r.volumeDeblai()).isEqualTo(50.0);
        assertThat(r.volumeRemblai()).isEqualTo(25.0);
        assertThat(r.volumeTotal()).isEqualTo(75.0);
        assertThat(r.volumeNet()).isEqualTo(25.0);
    }

    @Test
    @DisplayName("Trois profils : somme des deux segments")
    void troisProfils() {
        // S = 5, 10, 15 ; V = (5+10)/2×20 + (10+15)/2×10 = 150 + 125 = 275
        ResultatCubature r = calculer(
                concat(profilUniforme("P62", 5.0, 1.0),
                        profilUniforme("P63", 5.0, 2.0),
                        profilUniforme("P64", 5.0, 3.0)),
                20.0, 10.0);

        assertThat(r.details()).hasSize(2);
        assertThat(r.details().get(0).volumeDeblai()).isEqualTo(150.0);
        assertThat(r.details().get(1).volumeDeblai()).isEqualTo(125.0);
        assertThat(r.volumeDeblai()).isEqualTo(275.0);
    }

    @Test
    @DisplayName("Les profils sont pris dans l'ordre d'apparition, même si les lignes sont entremêlées")
    void ordreDApparition() {
        List<ProfilTopographique> melange = new ArrayList<>();
        List<ProfilTopographique> a = profilUniforme("P62", 5.0, 1.0);
        List<ProfilTopographique> b = profilUniforme("P63", 5.0, 2.0);
        for (int i = 0; i < 3; i++) {
            melange.add(a.get(i));
            melange.add(b.get(i));
        }
        ResultatCubature r = calculer(melange, 20.0);

        assertThat(r.details().get(0).profilDebut()).isEqualTo("P62");
        assertThat(r.volumeDeblai()).isEqualTo(150.0);
    }

    @Test
    @DisplayName("Les lignes incomplètes sont ignorées tant qu'il en reste une d'exploitable")
    void ignoreLignesIncompletes() {
        List<ProfilTopographique> p62 = List.of(
                ligne("P62", PositionProfil.G1, 5.0, 148.0, 149.0),
                ligne("P62", PositionProfil.A, null, 148.0, 149.0),     // largeur manquante
                ligne("P62", PositionProfil.D1, 5.0, null, 149.0));     // côte précédente manquante
        ResultatCubature r = calculer(concat(p62, profilUniforme("P63", 5.0, 1.0)), 10.0);

        // S1 = S2 = 5 → V = 5 × 10 = 50
        assertThat(r.volumeDeblai()).isEqualTo(50.0);
    }

    @Test
    @DisplayName("Valeurs décimales réalistes de la fiche et arrondi au millième")
    void valeursReelles() {
        // diff = 149.59 − 148.34 = 1.25 ; S = 5.5 × 1.25 = 6.875
        // diff = 149.80 − 148.50 = 1.30 ; S = 5.6 × 1.30 = 7.28
        List<ProfilTopographique> p62 = List.of(ligne("P62", PositionProfil.A, 5.5, 148.34, 149.59));
        List<ProfilTopographique> p63 = List.of(ligne("P63", PositionProfil.A, 5.6, 148.50, 149.80));
        ResultatCubature r = calculer(concat(p62, p63), 12.5);

        // V = (6.875 + 7.28)/2 × 12.5 = 88.469 (88.46875 arrondi)
        assertThat(r.volumeDeblai()).isCloseTo(88.469, offset(0.0005));
    }

    @Test
    @DisplayName("Le nom du profil est normalisé (P62 = p62 )")
    void normalisationNom() {
        List<ProfilTopographique> profils = concat(
                List.of(ligne("p62 ", PositionProfil.A, 5.0, 148.0, 149.0)),
                List.of(ligne("P62", PositionProfil.G1, 5.0, 148.0, 149.0)),
                List.of(ligne("P63", PositionProfil.A, 5.0, 148.0, 149.0)));
        ResultatCubature r = calculer(profils, 10.0);

        assertThat(r.details()).hasSize(1); // P62 regroupé, donc 2 profils → 1 segment
    }

    // ------------------------------------------------------------- validations

    @Test
    @DisplayName("Un seul profil : erreur")
    void unSeulProfil() {
        assertThatThrownBy(() -> calculer(profilUniforme("P62", 5.0, 1.0)))
                .isInstanceOf(DonneesInvalidesException.class)
                .hasMessageContaining("deux profils");
    }

    @Test
    @DisplayName("Liste de profils vide : erreur")
    void aucunProfil() {
        assertThatThrownBy(() -> service.calculer(new CalculerCubatureCommand(PROJET, "t", List.of(), List.of(10.0))))
                .isInstanceOf(DonneesInvalidesException.class);
    }

    @Test
    @DisplayName("Mauvais nombre de distances : erreur explicite")
    void mauvaisNombreDeDistances() {
        List<ProfilTopographique> trois = concat(profilUniforme("P62", 5.0, 1.0),
                profilUniforme("P63", 5.0, 1.0), profilUniforme("P64", 5.0, 1.0));
        assertThatThrownBy(() -> calculer(trois, 10.0))
                .isInstanceOf(DonneesInvalidesException.class)
                .hasMessageContaining("2 distance(s) attendue(s)");
    }

    @Test
    @DisplayName("Distance nulle, négative ou manquante : erreur")
    void distancesInvalides() {
        List<ProfilTopographique> deux = concat(profilUniforme("P62", 5.0, 1.0), profilUniforme("P63", 5.0, 1.0));
        assertThatThrownBy(() -> calculer(deux, 0.0)).isInstanceOf(DonneesInvalidesException.class);
        assertThatThrownBy(() -> calculer(deux, -5.0)).isInstanceOf(DonneesInvalidesException.class);
        assertThatThrownBy(() -> calculer(deux, (Double) null)).isInstanceOf(DonneesInvalidesException.class);
    }

    @Test
    @DisplayName("Profil sans aucune ligne exploitable : erreur nommant le profil")
    void profilInexploitable() {
        List<ProfilTopographique> p62 = List.of(ligne("P62", PositionProfil.A, 5.0, null, null));
        assertThatThrownBy(() -> calculer(concat(p62, profilUniforme("P63", 5.0, 1.0)), 10.0))
                .isInstanceOf(DonneesInvalidesException.class)
                .hasMessageContaining("P62");
    }

    @Test
    @DisplayName("Le domaine refuse un profil incohérent")
    void validationDomaine() {
        assertThatThrownBy(() -> ligne("P62", PositionProfil.A, -1.0, 148.0, 149.0))
                .isInstanceOf(DonneesInvalidesException.class);
        assertThatThrownBy(() -> ligne(" ", PositionProfil.A, 5.0, 148.0, 149.0))
                .isInstanceOf(DonneesInvalidesException.class);
        assertThatThrownBy(() -> ligne("P62", null, 5.0, 148.0, 149.0))
                .isInstanceOf(DonneesInvalidesException.class);
        assertThatThrownBy(() -> new ProfilTopographique(null, PROJET, "P62", PositionProfil.A, 5.0, 148.0, 149.0, 1.5))
                .isInstanceOf(DonneesInvalidesException.class);
    }
}
