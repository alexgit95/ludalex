package com.alexgit95.ludalex.videos;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "entree_playlist_video", indexes = {
        @Index(name = "idx_entree_playlist", columnList = "playlist_id, position"),
        @Index(name = "idx_entree_video", columnList = "video_id") })
public class EntreePlaylist {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "playlist_id", nullable = false)
    private Playlist playlist;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "video_id", nullable = false)
    private Video video;

    @Column(nullable = false)
    private int position;

    protected EntreePlaylist() {
    }

    public EntreePlaylist(Playlist playlist, Video video, int position) {
        this.playlist = playlist;
        this.video = video;
        this.position = position;
    }

    public Long getId() { return id; }
    public Playlist getPlaylist() { return playlist; }
    public Video getVideo() { return video; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
}