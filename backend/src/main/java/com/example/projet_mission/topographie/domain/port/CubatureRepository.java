package com.example.projet_mission.topographie.domain.port;

import com.example.projet_mission.topographie.domain.model.ResultatCubature;

import java.util.List;
import java.util.Optional;

/**
 * Port de sortie : persistance des résultats de cubature.
 */
public interface CubatureRepository {

    ResultatCubature save(ResultatCubature cubature);

    /** Liste résumée (sans détails par segment), du plus récent au plus ancien. */
    List<ResultatCubature> findAll();

    /** Liste résumée filtrée par projet. */
    List<ResultatCubature> findByProjetId(Long projetId);

    /** Cubature complète, avec ses détails par segment. */
    Optional<ResultatCubature> findById(Long id);
}
