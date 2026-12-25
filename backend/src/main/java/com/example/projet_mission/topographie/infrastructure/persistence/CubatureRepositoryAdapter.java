package com.example.projet_mission.topographie.infrastructure.persistence;

import com.example.projet_mission.topographie.domain.model.ResultatCubature;
import com.example.projet_mission.topographie.domain.port.CubatureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Adaptateur du port {@link CubatureRepository} basé sur Spring Data JPA. */
@Repository
@RequiredArgsConstructor
public class CubatureRepositoryAdapter implements CubatureRepository {

    private final CubatureJpaRepository jpaRepository;
    private final CubatureMapper mapper;

    @Override
    @Transactional
    public ResultatCubature save(ResultatCubature cubature) {
        CubatureJpaEntity sauvee = jpaRepository.save(mapper.versEntite(cubature));
        return mapper.versDomaine(sauvee, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultatCubature> findAll() {
        return jpaRepository.findAllByOrderByDateCalculDesc().stream()
                .map(e -> mapper.versDomaine(e, false)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultatCubature> findByProjetId(Long projetId) {
        return jpaRepository.findByProjetIdOrderByDateCalculDesc(projetId).stream()
                .map(e -> mapper.versDomaine(e, false)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResultatCubature> findById(Long id) {
        return jpaRepository.findById(id).map(e -> mapper.versDomaine(e, true));
    }
}
