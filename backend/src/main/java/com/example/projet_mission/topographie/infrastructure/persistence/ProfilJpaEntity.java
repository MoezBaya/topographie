package com.example.projet_mission.topographie.infrastructure.persistence;

import com.example.projet_mission.topographie.domain.model.PositionProfil;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Entité JPA de la table {@code profil_topo}. */
@Entity
@Table(name = "profil_topo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProfilJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "projet_id", nullable = false)
    private Long projetId;

    @Column(name = "profil", nullable = false, length = 20)
    private String profil;

    @Enumerated(EnumType.STRING)
    @Column(name = "position", nullable = false, length = 10, columnDefinition = "VARCHAR(10)")
    private PositionProfil position;

    @Column(name = "largeur_totale")
    private Double largeurTotale;

    @Column(name = "cote_precedente")
    private Double cotePrecedente;

    @Column(name = "cote_levee")
    private Double coteLevee;

    @Column(name = "confiance_ocr")
    private Double confianceOcr;
}
