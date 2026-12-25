package com.example.projet_mission.topographie.infrastructure.web.dto;

import com.example.projet_mission.topographie.application.dto.ProfilDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Corps de {@code POST /v1/api/topographie/profils}. */
public record SauvegardeProfilsRequest(
        @NotNull(message = "Le projet est obligatoire") @Positive Long projetId,
        @NotEmpty(message = "La liste de profils est vide") @Size(max = 500) List<@Valid ProfilDto> profils) {
}
