package com.example.projet_mission.topographie.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProfilJpaRepository extends JpaRepository<ProfilJpaEntity, Long> {

    List<ProfilJpaEntity> findByProjetIdOrderByIdAsc(Long projetId);
}
