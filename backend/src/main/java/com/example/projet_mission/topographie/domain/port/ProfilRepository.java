package com.example.projet_mission.topographie.domain.port;

import com.example.projet_mission.topographie.domain.model.ProfilTopographique;

import java.util.List;

/**
 * Port de sortie : persistance des profils topographiques.
 */
public interface ProfilRepository {

    List<ProfilTopographique> saveAll(List<ProfilTopographique> profils);

    List<ProfilTopographique> findByProjetId(Long projetId);
}
