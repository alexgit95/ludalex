package com.alexgit95.ludalex.videos;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JetonUploadVideoRepository extends JpaRepository<JetonUploadVideo, Long> {
    Optional<JetonUploadVideo> findByEmpreinte(String empreinte);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update JetonUploadVideo jeton set jeton.reserve = true "
            + "where jeton.empreinte = :empreinte and jeton.reserve = false and jeton.expireLe > :maintenant")
    int reserver(@Param("empreinte") String empreinte, @Param("maintenant") Instant maintenant);

    @Modifying
    @Query("delete from JetonUploadVideo jeton where jeton.expireLe <= :maintenant")
    void supprimerExpires(@Param("maintenant") Instant maintenant);
}