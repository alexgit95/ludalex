package com.alexgit95.ludalex.videos;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaylistRepository extends JpaRepository<Playlist, Long> {
    List<Playlist> findByActiveTrueOrderByPositionAscIdAsc();
    Optional<Playlist> findTopByOrderByPositionDesc();
    Optional<Playlist> findFirstByPositionLessThanOrderByPositionDescIdDesc(int position);
    Optional<Playlist> findFirstByPositionGreaterThanOrderByPositionAscIdAsc(int position);
}