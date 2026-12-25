package com.example.projet_mission.topographie.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CubatureJpaRepository extends JpaRepository<CubatureJpaEntity, Long> {

    List<CubatureJpaEntity> findAllByOrderByDateCalculDesc();

    List<CubatureJpaEntity> findByProjetIdOrderByDateCalculDesc(Long projetId);
}
