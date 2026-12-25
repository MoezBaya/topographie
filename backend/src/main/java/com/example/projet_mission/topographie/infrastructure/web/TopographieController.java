package com.example.projet_mission.topographie.infrastructure.web;

import com.example.projet_mission.topographie.application.TopographieService;
import com.example.projet_mission.topographie.application.command.CalculerCubatureCommand;
import com.example.projet_mission.topographie.application.dto.CubatureDto;
import com.example.projet_mission.topographie.application.dto.ProfilDto;
import com.example.projet_mission.topographie.domain.exception.ImageInvalideException;
import com.example.projet_mission.topographie.infrastructure.web.dto.CubatureRequest;
import com.example.projet_mission.topographie.infrastructure.web.dto.CubatureResponse;
import com.example.projet_mission.topographie.infrastructure.web.dto.OcrExtractionResponse;
import com.example.projet_mission.topographie.infrastructure.web.dto.SauvegardeProfilsRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
//import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * API REST du module topographie.
 * Nécessite {@code @EnableMethodSecurity} dans la configuration de sécurité du projet.
 */
@RestController
@RequestMapping("/v1/api/topographie")
//@PreAuthorize("hasAnyRole('DIRECTEUR', 'DIRECTEUR_LOGISTIQUE', 'CHEF_DE_PARC')")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Topographie", description = "OCR de fiches topographiques et calcul de cubature")
public class TopographieController {

    private final TopographieService topographieService;

    @Operation(summary = "Extraire le tableau d'une photo de fiche (OCR)",
            description = "Image JPEG/PNG de 10 Mo maximum. Le résultat est à corriger manuellement.")
    @PostMapping(value = "/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OcrExtractionResponse extraire(@RequestPart("image") MultipartFile image) {
        byte[] contenu;
        try {
            contenu = image.getBytes();
        } catch (IOException e) {
            throw new ImageInvalideException("Impossible de lire l'image envoyée.");
        }
        return OcrExtractionResponse.de(topographieService.extraireDepuisImage(contenu, image.getContentType()));
    }

    @Operation(summary = "Enregistrer les profils corrigés d'un projet")
    @PostMapping("/profils")
    @ResponseStatus(HttpStatus.CREATED)
    public List<ProfilDto> sauvegarderProfils(@Valid @RequestBody SauvegardeProfilsRequest requete) {
        return topographieService.sauvegarderProfils(requete.projetId(), requete.profils());
    }

    @Operation(summary = "Lister les profils enregistrés d'un projet")
    @GetMapping("/profils")
    public List<ProfilDto> listerProfils(@RequestParam Long projetId) {
        return topographieService.listerProfils(projetId);
    }

    @Operation(summary = "Calculer et enregistrer une cubature",
            description = "Méthode des sections : V = Σ [(S_i + S_i+1) / 2] × L_i. Hypothèse : sections rectangulaires.")
    @PostMapping("/cubature")
    @ResponseStatus(HttpStatus.CREATED)
    public CubatureResponse calculerCubature(@Valid @RequestBody CubatureRequest requete) {
        var profils = requete.profils().stream().map(p -> p.versDomaine(requete.projetId())).toList();
        var commande = new CalculerCubatureCommand(requete.projetId(), requete.nom(), profils, requete.distances());
        return CubatureResponse.de(topographieService.calculerEtEnregistrer(commande));
    }

    @Operation(summary = "Lister les cubatures (résumé, sans détails)")
    @GetMapping("/cubatures")
    public List<CubatureDto> listerCubatures(@RequestParam(required = false) Long projetId) {
        return topographieService.listerCubatures(projetId);
    }

    @Operation(summary = "Détail d'une cubature, segment par segment")
    @GetMapping("/cubatures/{id}")
    public CubatureResponse obtenirCubature(@PathVariable Long id) {
        return CubatureResponse.de(topographieService.obtenirCubature(id));
    }
}
