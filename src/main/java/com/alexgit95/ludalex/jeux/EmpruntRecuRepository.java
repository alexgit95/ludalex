package com.alexgit95.ludalex.jeux;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmpruntRecuRepository extends JpaRepository<EmpruntRecu, Long> {

    @Query("select e from EmpruntRecu e where e.jeu.id = :jeuId and e.dateRetour is null")
    Optional<EmpruntRecu> trouverEnCours(@Param("jeuId") Long jeuId);

    @Query("select case when count(e) > 0 then true else false end from EmpruntRecu e where e.jeu.id = :jeuId")
    boolean aUnHistorique(@Param("jeuId") Long jeuId);

    @Query("select e from EmpruntRecu e where e.jeu.id = :jeuId order by e.datePret desc, e.id desc")
    List<EmpruntRecu> historique(@Param("jeuId") Long jeuId);

        @Query("select new com.alexgit95.ludalex.jeux.EmpruntRecuJeu(e.jeu.id, e.preteur, e.datePret, e.dateRetour) "
            + "from EmpruntRecu e where e.jeu.id in :jeuIds and not exists "
            + "(select autre.id from EmpruntRecu autre where autre.jeu = e.jeu and "
            + "(autre.datePret > e.datePret or (autre.datePret = e.datePret and autre.id > e.id)))")
        List<EmpruntRecuJeu> derniersParJeu(@Param("jeuIds") Collection<Long> jeuIds);

    @Modifying
    @Query("delete from EmpruntRecu e where e.jeu.id = :jeuId")
    void supprimerParJeu(@Param("jeuId") Long jeuId);
}