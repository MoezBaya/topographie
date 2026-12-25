package com.example.projet_mission.topographie.domain.model;

/**
 * Détail du calcul entre deux profils consécutifs (profil i → profil i+1).
 * Surfaces en m², distance en m, volumes en m³.
 */
public record SegmentCubature(
        String profilDebut,
        String profilFin,
        double distance,
        double surfaceDeblaiDebut,
        double surfaceDeblaiFin,
        double surfaceRemblaiDebut,
        double surfaceRemblaiFin,
        double volumeDeblai,
        double volumeRemblai) {
}
