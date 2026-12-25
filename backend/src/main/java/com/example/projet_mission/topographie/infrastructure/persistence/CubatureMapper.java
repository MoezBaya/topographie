package com.example.projet_mission.topographie.infrastructure.persistence;

import com.example.projet_mission.topographie.domain.model.ResultatCubature;
import com.example.projet_mission.topographie.domain.model.SegmentCubature;
import org.springframework.stereotype.Component;

import java.util.List;

/** Conversion domaine ⇄ entités JPA pour les cubatures. */
@Component
public class CubatureMapper {

    public CubatureJpaEntity versEntite(ResultatCubature r) {
        CubatureJpaEntity e = new CubatureJpaEntity();
        e.setId(r.id());
        e.setProjetId(r.projetId());
        e.setNom(r.nom());
        e.setVolumeDeblai(r.volumeDeblai());
        e.setVolumeRemblai(r.volumeRemblai());
        e.setVolumeTotal(r.volumeTotal());
        e.setVolumeNet(r.volumeNet());
        e.setDateCalcul(r.dateCalcul());

        int ordre = 0;
        for (SegmentCubature s : r.details()) {
            CubatureSegmentJpaEntity seg = new CubatureSegmentJpaEntity();
            seg.setCubature(e);
            seg.setOrdre(ordre++);
            seg.setProfilDebut(s.profilDebut());
            seg.setProfilFin(s.profilFin());
            seg.setDistance(s.distance());
            seg.setSurfaceDeblaiDebut(s.surfaceDeblaiDebut());
            seg.setSurfaceDeblaiFin(s.surfaceDeblaiFin());
            seg.setSurfaceRemblaiDebut(s.surfaceRemblaiDebut());
            seg.setSurfaceRemblaiFin(s.surfaceRemblaiFin());
            seg.setVolumeDeblai(s.volumeDeblai());
            seg.setVolumeRemblai(s.volumeRemblai());
            e.getSegments().add(seg);
        }
        return e;
    }

    /**
     * @param avecDetails false pour les listes : évite de charger les segments (pas de N+1)
     */
    public ResultatCubature versDomaine(CubatureJpaEntity e, boolean avecDetails) {
        List<SegmentCubature> details = avecDetails
                ? e.getSegments().stream()
                    .map(s -> new SegmentCubature(s.getProfilDebut(), s.getProfilFin(), s.getDistance(),
                            s.getSurfaceDeblaiDebut(), s.getSurfaceDeblaiFin(),
                            s.getSurfaceRemblaiDebut(), s.getSurfaceRemblaiFin(),
                            s.getVolumeDeblai(), s.getVolumeRemblai()))
                    .toList()
                : List.of();
        return new ResultatCubature(e.getId(), e.getProjetId(), e.getNom(),
                e.getVolumeDeblai(), e.getVolumeRemblai(), e.getVolumeTotal(), e.getVolumeNet(),
                e.getDateCalcul(), details);
    }
}
