package com.alexgit95.ludalex.parties;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartieRepository extends JpaRepository<Partie, Long> {

    /** Lieu distinct et nombre de parties qui l'utilisent. */
    record LieuCompte(String lieu, long parties) {
    }

    @Override
    @EntityGraph(attributePaths = "jeu")
    Page<Partie> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "jeu")
    Page<Partie> findByJeuId(Long jeuId, Pageable pageable);

    @EntityGraph(attributePaths = "jeu")
    @Query("select p from Partie p where (:jeuId is null or p.jeu.id = :jeuId) and p.lieu = :lieu")
    Page<Partie> filtrerParLieu(@Param("jeuId") Long jeuId, @Param("lieu") String lieu, Pageable pageable);

    @EntityGraph(attributePaths = "jeu")
    @Query("select p from Partie p where (:jeuId is null or p.jeu.id = :jeuId) "
            + "and (p.lieu is null or trim(p.lieu) = '')")
    Page<Partie> filtrerSansLieu(@Param("jeuId") Long jeuId, Pageable pageable);

    @Query("select new com.alexgit95.ludalex.parties.PartieRepository$LieuCompte(p.lieu, count(p)) "
            + "from Partie p where p.lieu is not null and trim(p.lieu) <> '' "
            + "group by p.lieu order by lower(p.lieu), p.lieu")
    List<LieuCompte> compterParLieu();

    @Query("select count(p) from Partie p where p.lieu is null or trim(p.lieu) = ''")
    long compterSansLieu();

    @Query("select count(p) from Partie p where p.lieu in :lieux")
    long compterDansLieux(@Param("lieux") Collection<String> lieux);

    @Modifying
    @Query("update Partie p set p.lieu = :canonique where p.lieu in :lieux")
    int remplacerLieux(@Param("lieux") Collection<String> lieux, @Param("canonique") String canonique);

    @Query("select p from Partie p join fetch p.jeu where p.id = :id")
    Optional<Partie> trouverAvecJeu(@Param("id") Long id);

    boolean existsByJeuId(Long jeuId);

    /** Parties terminées en direct après l'instant donné, de la plus récente à la plus ancienne. */
    @Query("select p from Partie p join fetch p.jeu where p.statut = com.alexgit95.ludalex.parties.StatutPartie.TERMINEE "
            + "and p.termineeLe > :depuis order by p.termineeLe desc")
    List<Partie> terminesDepuis(@Param("depuis") java.time.Instant depuis, Pageable pageable);

    /** Partie en cours ou en pause (au plus une). */
    @Query("select p from Partie p join fetch p.jeu where p.statut in "
            + "(com.alexgit95.ludalex.parties.StatutPartie.EN_COURS, com.alexgit95.ludalex.parties.StatutPartie.EN_PAUSE)")
    List<Partie> trouverActives();

    /** Dernières parties d'un statut donné pour un jeu (la taille de la page borne le résultat). */
        @EntityGraph(attributePaths = "jeu")
    List<Partie> findByJeuIdAndStatutOrderByDatePartieDescIdDesc(Long jeuId, StatutPartie statut, Pageable pageable);

        @EntityGraph(attributePaths = "jeu")
        List<Partie> findByStatutOrderByDatePartieDescIdDesc(StatutPartie statut, Pageable pageable);

    /** Lieux déjà saisis commençant par le motif (déjà en minuscules et échappé avec « ! »). */
    @Query("select distinct p.lieu from Partie p where p.lieu is not null "
            + "and lower(p.lieu) like :motif escape '!' order by p.lieu")
    List<String> lieuxCommencantPar(@Param("motif") String motif, Pageable pageable);

    @Query("select p from Participation p join fetch p.joueur left join fetch p.equipe "
            + "where p.partie.id in :ids order by p.id")
    List<Participation> participationsDesParties(@Param("ids") Collection<Long> ids);
}
