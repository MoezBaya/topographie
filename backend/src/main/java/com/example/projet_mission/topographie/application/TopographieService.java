package com.example.projet_mission.topographie.application;

import com.example.projet_mission.topographie.application.command.CalculerCubatureCommand;
import com.example.projet_mission.topographie.application.dto.CubatureDto;
import com.example.projet_mission.topographie.application.dto.LigneExtraiteDto;
import com.example.projet_mission.topographie.application.dto.ProfilDto;
import com.example.projet_mission.topographie.domain.exception.ImageInvalideException;
import com.example.projet_mission.topographie.domain.exception.RessourceIntrouvableException;
import com.example.projet_mission.topographie.domain.model.CelluleOcr;
import com.example.projet_mission.topographie.domain.model.ProfilTopographique;
import com.example.projet_mission.topographie.domain.model.ResultatCubature;
import com.example.projet_mission.topographie.domain.port.CubatureRepository;
import com.example.projet_mission.topographie.domain.port.OcrPort;
import com.example.projet_mission.topographie.domain.port.ProfilRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

/**
 * Orchestration des cas d'usage du module topographie : OCR, sauvegarde des profils,
 * calcul et consultation des cubatures.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TopographieService {

    /** Taille maximale d'une image : 10 Mo. */
    public static final long TAILLE_MAX_OCTETS = 10L * 1024 * 1024;
    private static final Set<String> TYPES_ACCEPTES = Set.of("image/jpeg", "image/png");

    private final OcrPort ocrPort;
    private final OcrTableParser ocrTableParser;
    private final ProfilRepository profilRepository;
    private final CubatureRepository cubatureRepository;
    private final CubatureService cubatureService;

    // ------------------------------------------------------------------ OCR

    /** Extrait les lignes de la fiche à partir de la photo. Le résultat DOIT être corrigé par l'utilisateur. */
    public List<LigneExtraiteDto> extraireDepuisImage(byte[] contenu, String contentType) {
        verifierImage(contenu, contentType);
        List<CelluleOcr> cellules = ocrPort.extraireTableau(contenu, contentType);
        List<LigneExtraiteDto> lignes = ocrTableParser.parser(cellules);
        log.info("OCR terminé : {} cellules lues, {} lignes extraites", cellules.size(), lignes.size());
        return lignes;
    }

    private void verifierImage(byte[] contenu, String contentType) {
        if (contenu == null || contenu.length == 0) {
            throw new ImageInvalideException("L'image est vide.");
        }
        if (contenu.length > TAILLE_MAX_OCTETS) {
            throw new ImageInvalideException("L'image dépasse la taille maximale de 10 Mo.");
        }
        if (contentType == null || !TYPES_ACCEPTES.contains(contentType.toLowerCase())) {
            throw new ImageInvalideException("Type d'image non accepté (JPEG ou PNG uniquement).");
        }
        // Le Content-Type est fourni par le client : on vérifie aussi la signature réelle du fichier.
        boolean jpeg = contenu.length > 3
                && (contenu[0] & 0xFF) == 0xFF && (contenu[1] & 0xFF) == 0xD8 && (contenu[2] & 0xFF) == 0xFF;
        boolean png = contenu.length > 4
                && (contenu[0] & 0xFF) == 0x89 && contenu[1] == 'P' && contenu[2] == 'N' && contenu[3] == 'G';
        if (!jpeg && !png) {
            throw new ImageInvalideException("Le contenu du fichier n'est ni un JPEG ni un PNG valide.");
        }
    }

    // --------------------------------------------------------------- Profils

    /** Enregistre les profils corrigés (ajout : les profils existants du projet sont conservés). */
    @Transactional
    public List<ProfilDto> sauvegarderProfils(Long projetId, List<ProfilDto> profils) {
        List<ProfilTopographique> aSauver = profils.stream().map(p -> p.versDomaine(projetId)).toList();
        List<ProfilTopographique> sauves = profilRepository.saveAll(aSauver);
        log.info("{} profils enregistrés pour le projet {}", sauves.size(), projetId);
        return sauves.stream().map(ProfilDto::depuisDomaine).toList();
    }

    @Transactional(readOnly = true)
    public List<ProfilDto> listerProfils(Long projetId) {
        return profilRepository.findByProjetId(projetId).stream().map(ProfilDto::depuisDomaine).toList();
    }

    // -------------------------------------------------------------- Cubature

    /** Calcule la cubature puis l'enregistre pour qu'elle apparaisse dans la liste des projets. */
    @Transactional
    public CubatureDto calculerEtEnregistrer(CalculerCubatureCommand commande) {
        ResultatCubature calcule = cubatureService.calculer(avecNomParDefaut(commande));
        ResultatCubature enregistre = cubatureRepository.save(calcule);
        log.info("Cubature {} enregistrée (projet {}) : déblai={} m³, remblai={} m³",
                enregistre.id(), enregistre.projetId(), enregistre.volumeDeblai(), enregistre.volumeRemblai());
        return CubatureDto.depuisDomaine(enregistre);
    }

    @Transactional(readOnly = true)
    public List<CubatureDto> listerCubatures(Long projetId) {
        List<ResultatCubature> liste = projetId == null
                ? cubatureRepository.findAll()
                : cubatureRepository.findByProjetId(projetId);
        return liste.stream().map(CubatureDto::depuisDomaine).toList();
    }

    @Transactional(readOnly = true)
    public CubatureDto obtenirCubature(Long id) {
        return cubatureRepository.findById(id)
                .map(CubatureDto::depuisDomaine)
                .orElseThrow(() -> new RessourceIntrouvableException("Cubature introuvable : " + id));
    }

    private CalculerCubatureCommand avecNomParDefaut(CalculerCubatureCommand c) {
        if (c.nom() != null && !c.nom().isBlank()) {
            return c;
        }
        String nom = "Cubature du " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        return new CalculerCubatureCommand(c.projetId(), nom, c.profils(), c.distances());
    }
}
