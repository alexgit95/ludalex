package com.alexgit95.ludalex.videos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "playlist_video")
public class Playlist {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String nom;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private int position;

    protected Playlist() {
    }

    public Playlist(String nom, boolean active, int position) {
        this.nom = nom;
        this.active = active;
        this.position = position;
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public boolean isActive() { return active; }
    public int getPosition() { return position; }
    public void setNom(String nom) { this.nom = nom; }
    public void setActive(boolean active) { this.active = active; }
    public void setPosition(int position) { this.position = position; }
}