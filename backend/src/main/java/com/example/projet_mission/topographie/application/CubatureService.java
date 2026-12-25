package com.example.projet_mission.topographie.application;

import com.example.projet_mission.topographie.application.command.CalculerCubatureCommand;
import com.example.projet_mission.topographie.domain.exception.DonneesInvalidesException;
import com.example.projet_mission.topographie.domain.model.ProfilTopographique;
import com.example.projet_mission.topographie.domain.model.ResultatCubature;
import com.example.projet_mission.topographie.domain.model.SegmentCubature;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


@Service
@Slf4j
public class CubatureService {

    /** Surfaces d'un profil, en m². */
    private record SectionProfil(String profil, double surfaceDeblai, double surfaceRemblai) {
    }

    public ResultatCubature calculer(CalculerCubatureCommand commande) {
        Map<String, List<ProfilTopographique>> parProfil = regrouperParProfil(commande.profils());
        if (parProfil.size() < 2) {
            throw new DonneesInvalidesException(
                    "Au moins deux profils sont nécessaires pour calculer un volume.");
        }
        List<Double> distances = verifierDistances(commande.distances(), parProfil.size() - 1, parProfil.size());

        List<SectionProfil> sections = parProfil.entrySet().stream()
                .map(e -> calculerSection(e.getKey(), e.getValue()))
                .toList();

        List<SegmentCubature> details = new ArrayList<>();
        double totalDeblai = 0;
        double totalRemblai = 0;
        for (int i = 0; i < sections.size() - 1; i++) {
            SectionProfil a = sections.get(i);
            SectionProfil b = sections.get(i + 1);
            double distance = distances.get(i);

            double volumeDeblai = (a.surfaceDeblai() + b.surfaceDeblai()) / 2.0 * distance;
            double volumeRemblai = (a.surfaceRemblai() + b.surfaceRemblai()) / 2.0 * distance;
            totalDeblai += volumeDeblai;
            totalRemblai += volumeRemblai;

            details.add(new SegmentCubature(a.profil(), b.profil(), distance,
                    arrondir(a.surfaceDeblai()), arrondir(b.surfaceDeblai()),
                    arrondir(a.surfaceRemblai()), arrondir(b.surfaceRemblai()),
                    arrondir(volumeDeblai), arrondir(volumeRemblai)));
        }

        log.debug("Cubature calculée sur {} profils : déblai={} m³, remblai={} m³",
                sections.size(), totalDeblai, totalRemblai);

        return new ResultatCubature(null, commande.projetId(), commande.nom(),
                arrondir(totalDeblai), arrondir(totalRemblai),
                arrondir(totalDeblai + totalRemblai), arrondir(totalDeblai - totalRemblai),
                LocalDateTime.now(), details);
    }

    /** Regroupe les lignes par profil en conservant l'ordre d'apparition sur la fiche. */
    private Map<String, List<ProfilTopographique>> regrouperParProfil(List<ProfilTopographique> profils) {
        if (profils == null || profils.isEmpty()) {
            throw new DonneesInvalidesException("Aucun profil fourni pour le calcul de cubature.");
        }
        Map<String, List<ProfilTopographique>> resultat = new LinkedHashMap<>();
        for (ProfilTopographique p : profils) {
            resultat.computeIfAbsent(p.profil().trim().toUpperCase(Locale.ROOT), k -> new ArrayList<>()).add(p);
        }
        return resultat;
    }

    private List<Double> verifierDistances(List<Double> distances, int attendu, int nbProfils) {
        if (distances == null || distances.size() != attendu) {
            throw new DonneesInvalidesException(String.format(
                    "%d distance(s) attendue(s) pour %d profils, %d reçue(s).",
                    attendu, nbProfils, distances == null ? 0 : distances.size()));
        }
        for (int i = 0; i < distances.size(); i++) {
            Double d = distances.get(i);
            if (d == null || !Double.isFinite(d) || d <= 0) {
                throw new DonneesInvalidesException(
                        "La distance n°" + (i + 1) + " doit être un nombre strictement positif.");
            }
        }
        return distances;
    }

    /** Section rectangulaire moyenne d'un profil à partir de ses points de mesure. */
    private SectionProfil calculerSection(String profil, List<ProfilTopographique> lignes) {
        List<ProfilTopographique> exploitables = lignes.stream()
                .filter(ProfilTopographique::estExploitablePourCubature)
                .toList();
        if (exploitables.isEmpty()) {
            throw new DonneesInvalidesException("Profil " + profil
                    + " : aucune ligne exploitable (largeur, côte précédente et côte levée requises).");
        }
        double n = exploitables.size();
        double largeurMoyenne = exploitables.stream().mapToDouble(ProfilTopographique::largeurTotale).sum() / n;
        double epaisseurDeblai = exploitables.stream().mapToDouble(p -> Math.max(p.difference(), 0)).sum() / n;
        double epaisseurRemblai = exploitables.stream().mapToDouble(p -> Math.max(-p.difference(), 0)).sum() / n;
        return new SectionProfil(profil, largeurMoyenne * epaisseurDeblai, largeurMoyenne * epaisseurRemblai);
    }

    /** Arrondi au millième (mm³ de précision inutile sur un chantier). */
    private static double arrondir(double valeur) {
        return BigDecimal.valueOf(valeur).setScale(3, RoundingMode.HALF_UP).doubleValue();
    }
}
