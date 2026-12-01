package com.alexgit95.ludalex.videos;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EntreePlaylistRepository extends JpaRepository<EntreePlaylist, Long> {
    List<EntreePlaylist> findByPlaylistIdOrderByPositionAscIdAsc(Long playlistId);
        @EntityGraph(attributePaths = "video")
        Page<EntreePlaylist> findByPlaylistIdOrderByPositionAscIdAsc(Long playlistId, Pageable pageable);
    Optional<EntreePlaylist> findTopByPlaylistIdOrderByPositionDesc(Long playlistId);
        Optional<EntreePlaylist> findFirstByPlaylistIdAndPositionLessThanOrderByPositionDescIdDesc(Long playlistId,
            int position);
        Optional<EntreePlaylist> findFirstByPlaylistIdAndPositionGreaterThanOrderByPositionAscIdAsc(Long playlistId,
            int position);
            @EntityGraph(attributePaths = { "video", "playlist" })
            @Query("select entree from EntreePlaylist entree where entree.playlist.active = true "
                + "order by entree.playlist.position, entree.playlist.id, entree.position, entree.id")
            List<EntreePlaylist> premiereActive(Pageable pageable);

            @EntityGraph(attributePaths = { "video", "playlist" })
            @Query("select entree from EntreePlaylist entree where entree.playlist.active = true and "
                + "(entree.playlist.position > :positionPlaylist or "
                + "(entree.playlist.position = :positionPlaylist and entree.playlist.id > :playlistId) or "
                + "(entree.playlist.id = :playlistId and (entree.position > :positionEntree or "
                + "(entree.position = :positionEntree and entree.id > :entreeId)))) "
                + "order by entree.playlist.position, entree.playlist.id, entree.position, entree.id")
            List<EntreePlaylist> suivanteActive(@Param("positionPlaylist") int positionPlaylist,
                @Param("playlistId") Long playlistId, @Param("positionEntree") int positionEntree,
                @Param("entreeId") Long entreeId, Pageable pageable);

            @EntityGraph(attributePaths = { "video", "playlist" })
            @Query("select entree from EntreePlaylist entree where entree.id = :id")
            Optional<EntreePlaylist> trouverPourLecture(@Param("id") Long id);
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from EntreePlaylist entree where entree.playlist.id = :playlistId")
    void supprimerParPlaylist(@Param("playlistId") Long playlistId);
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from EntreePlaylist entree where entree.video.id = :videoId")
    void supprimerParVideo(@Param("videoId") Long videoId);
}