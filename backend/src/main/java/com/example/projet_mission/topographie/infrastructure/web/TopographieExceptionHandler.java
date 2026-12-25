package com.example.projet_mission.topographie.infrastructure.web;

import com.example.projet_mission.topographie.domain.exception.DonneesInvalidesException;
import com.example.projet_mission.topographie.domain.exception.ImageInvalideException;
import com.example.projet_mission.topographie.domain.exception.OcrIndisponibleException;
import com.example.projet_mission.topographie.domain.exception.RessourceIntrouvableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestion centralisée des erreurs du module topographie (format RFC 7807 / ProblemDetail).
 * Limité au contrôleur du module pour ne pas interférer avec le reste de l'application.
 * Les messages ne révèlent jamais de détails techniques internes.
 */
@RestControllerAdvice(basePackageClasses = TopographieController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class TopographieExceptionHandler {

    @ExceptionHandler(DonneesInvalidesException.class)
    public ProblemDetail donneesInvalides(DonneesInvalidesException e) {
        return probleme(HttpStatus.BAD_REQUEST, "Données invalides", e.getMessage());
    }

    @ExceptionHandler(ImageInvalideException.class)
    public ProblemDetail imageInvalide(ImageInvalideException e) {
        return probleme(HttpStatus.BAD_REQUEST, "Image invalide", e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail imageTropGrosse(MaxUploadSizeExceededException e) {
        return probleme(HttpStatusCode.valueOf(413), "Image trop volumineuse",
                "L'image dépasse la taille maximale de 10 Mo.");
    }

    @ExceptionHandler(OcrIndisponibleException.class)
    public ProblemDetail ocrIndisponible(OcrIndisponibleException e) {
        log.error("OCR indisponible", e);
        return probleme(HttpStatus.SERVICE_UNAVAILABLE, "Service OCR indisponible",
                "Le service d'extraction est momentanément indisponible. Réessayez plus tard ou saisissez les valeurs manuellement.");
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ProblemDetail introuvable(RessourceIntrouvableException e) {
        return probleme(HttpStatus.NOT_FOUND, "Ressource introuvable", e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException e) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> erreurs.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ProblemDetail pd = probleme(HttpStatus.BAD_REQUEST, "Validation échouée",
                "Certaines valeurs sont invalides.");
        pd.setProperty("erreurs", erreurs);
        return pd;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail corpsIllisible(HttpMessageNotReadableException e) {
        return probleme(HttpStatus.BAD_REQUEST, "Requête illisible",
                "Le corps de la requête est mal formé (valeur ou position invalide ?).");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integrite(DataIntegrityViolationException e) {
        log.warn("Violation d'intégrité : {}", e.getMostSpecificCause().getMessage());
        return probleme(HttpStatus.CONFLICT, "Conflit de données",
                "Enregistrement impossible : le projet indiqué n'existe pas ou les données sont incohérentes.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail inattendue(Exception e) {
        log.error("Erreur inattendue dans le module topographie", e);
        return probleme(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne", "Une erreur inattendue est survenue.");
    }

    private ProblemDetail probleme(HttpStatusCode statut, String titre, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, detail);
        pd.setTitle(titre);
        return pd;
    }
}
