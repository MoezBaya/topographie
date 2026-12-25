package com.example.projet_mission.topographie.domain.exception;

/**
 * Levée lorsque le service OCR (Python) est injoignable ou répond en erreur.
 */
public class OcrIndisponibleException extends RuntimeException {

    public OcrIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
