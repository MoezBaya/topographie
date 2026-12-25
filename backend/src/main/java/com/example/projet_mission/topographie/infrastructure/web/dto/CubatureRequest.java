package com.example.projet_mission.topographie.infrastructure.web.dto;

import com.example.projet_mission.topographie.application.dto.ProfilDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corps de {@code POST /v1/api/topographie/cubature}.
 *
 * @param distances distances (m) entre profils consécutifs : [L1, L2, ...],
 *                  soit (nombre de profils distincts − 1) valeurs
 */
public record CubatureRequest(
        @NotNull(message = "Le projet est obligatoire") @Positive Long projetId,
        @Size(max = 150) String nom,
        @NotEmpty(message = "La liste de profils est vide") @Size(max = 500) List<@Valid ProfilDto> profils,
        @NotEmpty(message = "Les distances sont obligatoires")
        List<@NotNull(message = "Distance manquante") @Positive(message = "Une distance doit être positive") Double> distances) {
}
