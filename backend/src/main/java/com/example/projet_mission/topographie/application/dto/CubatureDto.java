package com.example.projet_mission.topographie.application.dto;

import com.example.projet_mission.topographie.domain.model.ResultatCubature;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Résultat de cubature exposé par la couche application.
 */
public record CubatureDto(
        Long id,
        Long projetId,
        String nom,
        double volumeDeblai,
        double volumeRemblai,
        double volumeTotal,
        double volumeNet,
        LocalDateTime dateCalcul,
        List<SegmentDto> details) {

    /** Détail d'un segment entre deux profils consécutifs. */
    public record SegmentDto(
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

    public static CubatureDto depuisDomaine(ResultatCubature r) {
        List<SegmentDto> segments = r.details().stream()
                .map(s -> new SegmentDto(s.profilDebut(), s.profilFin(), s.distance(),
                        s.surfaceDeblaiDebut(), s.surfaceDeblaiFin(),
                        s.surfaceRemblaiDebut(), s.surfaceRemblaiFin(),
                        s.volumeDeblai(), s.volumeRemblai()))
                .toList();
        return new CubatureDto(r.id(), r.projetId(), r.nom(), r.volumeDeblai(), r.volumeRemblai(),
                r.volumeTotal(), r.volumeNet(), r.dateCalcul(), segments);
    }
}
