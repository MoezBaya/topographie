package com.example.projet_mission.topographie.domain.exception;

/**
 * Levée lorsque les données métier (profils, distances...) sont invalides.
 * Exception du domaine : elle ne dépend d'aucun framework.
 */
public class DonneesInvalidesException extends RuntimeException {

    public DonneesInvalidesException(String message) {
        super(message);
    }
}
