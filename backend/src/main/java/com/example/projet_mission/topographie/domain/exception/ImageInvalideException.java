package com.example.projet_mission.topographie.domain.exception;

/**
 * Levée lorsque l'image envoyée est refusée (type, taille, contenu illisible
 * ou aucun tableau détecté).
 */
public class ImageInvalideException extends RuntimeException {

    public ImageInvalideException(String message) {
        super(message);
    }
}
