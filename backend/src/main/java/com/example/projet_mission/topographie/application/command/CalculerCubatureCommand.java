package com.example.projet_mission.topographie.application.command;

import com.example.projet_mission.topographie.domain.model.ProfilTopographique;

import java.util.List;

/**
 * Commande de calcul de cubature.
 *
 * @param projetId  projet concerné
 * @param nom       libellé de la cubature (généré si vide)
 * @param profils   lignes de la fiche (plusieurs positions par profil)
 * @param distances distances en mètres entre profils consécutifs, dans l'ordre
 *                  d'apparition des profils : [L(P1→P2), L(P2→P3), ...]
 */
public record CalculerCubatureCommand(
        Long projetId,
        String nom,
        List<ProfilTopographique> profils,
        List<Double> distances) {
}
