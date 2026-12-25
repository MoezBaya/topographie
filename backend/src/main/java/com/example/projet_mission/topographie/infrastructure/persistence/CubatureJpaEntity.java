package com.example.projet_mission.topographie.infrastructure.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Entité JPA de la table {@code cubature_topo} (résultat global d'un calcul). */
@Entity
@Table(name = "cubature_topo")
@Getter
@Setter
@NoArgsConstructor
public class CubatureJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "projet_id", nullable = false)
    private Long projetId;

    @Column(name = "nom", nullable = false, length = 150)
    private String nom;

    @Column(name = "volume_deblai", nullable = false)
    private double volumeDeblai;

    @Column(name = "volume_remblai", nullable = false)
    private double volumeRemblai;

    @Column(name = "volume_total", nullable = false)
    private double volumeTotal;

    @Column(name = "volume_net", nullable = false)
    private double volumeNet;

    @Column(name = "date_calcul", nullable = false)
    private LocalDateTime dateCalcul;

    @OneToMany(mappedBy = "cubature", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("ordre ASC")
    private List<CubatureSegmentJpaEntity> segments = new ArrayList<>();
}
