package com.example.projet_mission.topographie.application;

import com.example.projet_mission.topographie.application.dto.LigneExtraiteDto;
import com.example.projet_mission.topographie.domain.model.CelluleOcr;
import com.example.projet_mission.topographie.domain.model.PositionProfil;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transforme les cellules brutes de l'OCR en lignes métier de la fiche topographique.
 *
 * <p>Colonnes attendues : 0 Profil, 1 Position, 2 Largeur totale, 3 Côte précédente,
 * 4 Côte levée.</p>
 *
 * <p>Règles de validation :</p>
 * <ul>
 *   <li>Position : uniquement G1, A ou D1 (tolérance OCR sur les confusions courantes)</li>
 *   <li>Cote : nombre décimal avec exactement 2 décimales (ex. 149,59)</li>
 *   <li>Largeur : nombre décimal avec 2 décimales (ex. 5,50)</li>
 *   <li>Les valeurs non valides sont retournées comme {@code null}, jamais comme 0</li>
 * </ul>
 */
@Component
public class OcrTableParser {

    private static final int COL_PROFIL = 0;
    private static final int COL_POSITION = 1;
    private static final int COL_LARGEUR = 2;
    private static final int COL_PRECEDENTE = 3;
    private static final int COL_LEVEE = 4;

    // Nombre décimal strict : 1 à 4 chiffres avant la virgule, exactement 2 après
    private static final Pattern NOMBRE_DECIMAL = Pattern.compile("^\\d{1,4}[.,]\\d{2}$");
    // Nombre entier (pour les cotes sans décimales, tolérance)
    private static final Pattern NOMBRE_ENTIER = Pattern.compile("^\\d{1,4}$");
    // Profil : P suivi de 1 à 4 chiffres
    private static final Pattern PROFIL = Pattern.compile("^P?(\\d{1,4})$");

    /**
     * Une ligne est conservée si elle contient au moins une Position valide
     * OU au moins deux champs numériques valides.
     */
    private static final int CHAMPS_MIN = 1;

    public List<LigneExtraiteDto> parser(List<CelluleOcr> cellules) {
        Map<Integer, Map<Integer, CelluleOcr>> grille = new TreeMap<>();
        for (CelluleOcr c : cellules) {
            if (c.ligne() == null || c.colonne() == null) {
                continue;
            }
            grille.computeIfAbsent(c.ligne(), k -> new TreeMap<>()).put(c.colonne(), c);
        }

        List<LigneExtraiteDto> resultat = new ArrayList<>();
        String profilCourant = null;
        double confianceProfilCourant = 0.0;

        for (Map<Integer, CelluleOcr> ligne : grille.values()) {
            String texteProfil = texte(ligne.get(COL_PROFIL));
            if (texteProfil.toLowerCase(Locale.ROOT).contains("profil")) {
                continue; // ligne d'en-tête
            }

            CelluleOcr cPosition = ligne.get(COL_POSITION);
            CelluleOcr cLargeur = ligne.get(COL_LARGEUR);
            CelluleOcr cPrecedente = ligne.get(COL_PRECEDENTE);
            CelluleOcr cLevee = ligne.get(COL_LEVEE);

            // Position : tolérance OCR renforcée
            PositionProfil position = PositionProfil.depuisTexteOcr(texte(cPosition)).orElse(null);

            // Nombres : validation stricte
            Double largeur = nombreStrict(texte(cLargeur));
            Double precedente = nombreStrict(texte(cPrecedente));
            Double levee = nombreStrict(texte(cLevee));

            // Filtre : conserver si Position valide OU au moins un nombre valide
            int champsLus = (position != null ? 1 : 0)
                    + (largeur != null ? 1 : 0)
                    + (precedente != null ? 1 : 0)
                    + (levee != null ? 1 : 0);
            if (champsLus < CHAMPS_MIN) {
                continue;
            }

            // Le profil n'est mis à jour que sur une vraie ligne de données
            if (!texteProfil.isBlank()) {
                profilCourant = normaliserProfil(texteProfil);
                confianceProfilCourant = confiance(ligne.get(COL_PROFIL));
            }

            // Confiance prudente : la plus faible des champs lus
            double conf = 1.0;
            conf = Math.min(conf, confianceChamp(cPosition, position != null));
            conf = Math.min(conf, confianceChamp(cLargeur, largeur != null));
            conf = Math.min(conf, confianceChamp(cPrecedente, precedente != null));
            conf = Math.min(conf, confianceChamp(cLevee, levee != null));
            if (!texteProfil.isBlank()) {
                conf = Math.min(conf, confianceProfilCourant);
            }

            resultat.add(new LigneExtraiteDto(
                    profilCourant,
                    position == null ? null : position.name(),
                    largeur, precedente, levee,
                    arrondir2(conf)));
        }
        return resultat;
    }

    static String normaliserProfil(String brut) {
        String s = brut.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        Matcher m = PROFIL.matcher(s);
        if (m.matches()) {
            return "P" + m.group(1);
        }
        return s.length() > 20 ? s.substring(0, 20) : s;
    }

    /**
     * Valide un nombre décimal au format français strict.
     * Accepte : "149,59", "149.59", "5,50", "5.50"
     * Rejette : "149344935" (trop de chiffres), "110" (pas de décimales),
     *           "0", "149,5" (une seule décimale)
     *
     * @return le nombre, ou null si le format est invalide
     */
    static Double nombreStrict(String brut) {
        if (brut == null || brut.isBlank()) {
            return null;
        }
        String s = brut.trim()
                .replace('O', '0').replace('o', '0')
                .replace('l', '1').replace('I', '1').replace('|', '1')
                .replace('S', '5').replace('B', '8')
                .replace(',', '.');

        // Nettoyer les espaces internes
        s = s.replaceAll("\\s+", "");

        if (!NOMBRE_DECIMAL.matcher(s).matches() && !NOMBRE_ENTIER.matcher(s).matches()) {
            return null;
        }

        // Un entier seul (ex. "110") est suspect pour une cote (149,59) ou une largeur (5,50)
        // On l'accepte uniquement s'il est petit (largeur possible : 1 à 20)
        if (NOMBRE_ENTIER.matcher(s).matches()) {
            try {
                double v = Double.parseDouble(s);
                if (v < 1 || v > 20) {
                    return null; // un entier > 20 n'est pas une largeur plausible
                }
                return v;
            } catch (NumberFormatException e) {
                return null;
            }
        }

        try {
            return Double.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String texte(CelluleOcr c) {
        return c == null || c.texte() == null ? "" : c.texte().trim();
    }

    private static double confiance(CelluleOcr c) {
        return c == null || c.confiance() == null ? 0.0
                : Math.max(0.0, Math.min(1.0, c.confiance()));
    }

    private static double confianceChamp(CelluleOcr c, boolean lu) {
        return lu ? confiance(c) : 0.0;
    }

    private static double arrondir2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
