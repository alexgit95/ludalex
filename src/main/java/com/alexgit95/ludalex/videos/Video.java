package com.alexgit95.ludalex.videos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "video")
public class Video {
    public enum Type { LOCALE, YOUTUBE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Type type;

    @Column(nullable = false, length = 255)
    private String reference;

    protected Video() {
    }

    public Video(String nom, Type type, String reference) {
        this.nom = nom;
        this.type = type;
        this.reference = reference;
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public Type getType() { return type; }
    public String getReference() { return reference; }
}