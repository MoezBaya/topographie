package com.example.projet_mission.topographie.domain.exception;

/**
 * Levée lorsqu'une ressource demandée (ex. une cubature) n'existe pas.
 */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
