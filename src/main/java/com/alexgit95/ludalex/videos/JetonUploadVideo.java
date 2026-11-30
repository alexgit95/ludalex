package com.alexgit95.ludalex.videos;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "jeton_upload_video", indexes = @Index(name = "uk_jeton_upload_empreinte",
        columnList = "empreinte", unique = true))
public class JetonUploadVideo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String empreinte;

    @Column(nullable = false, length = 200)
    private String nom;

    @Column(nullable = false, length = 4)
    private String format;

    @Column(name = "expire_le", nullable = false)
    private Instant expireLe;

    @Column(nullable = false)
    private boolean reserve;

    protected JetonUploadVideo() {
    }

    public JetonUploadVideo(String empreinte, String nom, String format, Instant expireLe) {
        this.empreinte = empreinte;
        this.nom = nom;
        this.format = format;
        this.expireLe = expireLe;
    }

    public String getEmpreinte() { return empreinte; }
    public String getNom() { return nom; }
    public String getFormat() { return format; }
    public Instant getExpireLe() { return expireLe; }
    public boolean isReserve() { return reserve; }
}