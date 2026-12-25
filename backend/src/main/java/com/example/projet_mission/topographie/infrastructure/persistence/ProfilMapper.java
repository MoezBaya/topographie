package com.example.projet_mission.topographie.infrastructure.persistence;

import com.example.projet_mission.topographie.domain.model.ProfilTopographique;
import org.springframework.stereotype.Component;

/** Conversion domaine ⇄ entité JPA pour les profils. */
@Component
public class ProfilMapper {

    public ProfilJpaEntity versEntite(ProfilTopographique p) {
        return ProfilJpaEntity.builder()
                .id(p.id())
                .projetId(p.projetId())
                .profil(p.profil())
                .position(p.position())
                .largeurTotale(p.largeurTotale())
                .cotePrecedente(p.cotePrecedente())
                .coteLevee(p.coteLevee())
                .confianceOcr(p.confianceOcr())
                .build();
    }

    public ProfilTopographique versDomaine(ProfilJpaEntity e) {
        return new ProfilTopographique(e.getId(), e.getProjetId(), e.getProfil(), e.getPosition(),
                e.getLargeurTotale(), e.getCotePrecedente(), e.getCoteLevee(), e.getConfianceOcr());
    }
}
