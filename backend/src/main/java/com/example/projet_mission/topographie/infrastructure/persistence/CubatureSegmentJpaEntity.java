package com.example.projet_mission.topographie.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Entité JPA de la table {@code cubature_segment_topo} (détail par segment). */
@Entity
@Table(name = "cubature_segment_topo")
@Getter
@Setter
@NoArgsConstructor
public class CubatureSegmentJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cubature_id", nullable = false)
    private CubatureJpaEntity cubature;

    @Column(name = "ordre", nullable = false)
    private int ordre;

    @Column(name = "profil_debut", nullable = false, length = 20)
    private String profilDebut;

    @Column(name = "profil_fin", nullable = false, length = 20)
    private String profilFin;

    @Column(name = "distance", nullable = false)
    private double distance;

    @Column(name = "surface_deblai_debut", nullable = false)
    private double surfaceDeblaiDebut;

    @Column(name = "surface_deblai_fin", nullable = false)
    private double surfaceDeblaiFin;

    @Column(name = "surface_remblai_debut", nullable = false)
    private double surfaceRemblaiDebut;

    @Column(name = "surface_remblai_fin", nullable = false)
    private double surfaceRemblaiFin;

    @Column(name = "volume_deblai", nullable = false)
    private double volumeDeblai;

    @Column(name = "volume_remblai", nullable = false)
    private double volumeRemblai;
}
