package com.example.projet_mission.topographie.infrastructure.persistence;

import com.example.projet_mission.topographie.domain.model.ProfilTopographique;
import com.example.projet_mission.topographie.domain.port.ProfilRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Adaptateur du port {@link ProfilRepository} basé sur Spring Data JPA. */
@Repository
@RequiredArgsConstructor
public class ProfilRepositoryAdapter implements ProfilRepository {

    private final ProfilJpaRepository jpaRepository;
    private final ProfilMapper mapper;

    @Override
    public List<ProfilTopographique> saveAll(List<ProfilTopographique> profils) {
        List<ProfilJpaEntity> entites = profils.stream().map(mapper::versEntite).toList();
        return jpaRepository.saveAll(entites).stream().map(mapper::versDomaine).toList();
    }

    @Override
    public List<ProfilTopographique> findByProjetId(Long projetId) {
        return jpaRepository.findByProjetIdOrderByIdAsc(projetId).stream().map(mapper::versDomaine).toList();
    }
}
