package com.alexgit95.ludalex.statistiques;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.alexgit95.ludalex.parties.StatutPartie;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * Requêtes agrégées des vues « Par jeu » et « Par joueur » : aucune partie n'est chargée comme entité, seules les
 * parties terminées et les joueurs non anonymisés sont comptés.
 */
@Repository
public class StatistiquesDetailRepository {

    public record ResultatJoueurJeu(Long joueurId, String nom, long parties, long victoires) {
    }

    public record ScoreRecord(int score, String joueur, LocalDate date) {
    }

    public record ResultatJeuJoueur(Long jeuId, String nom, boolean cooperatif, long parties, long victoires) {
    }

    public record JeuTrouve(Long id, String nom) {
    }

    private static final LocalDate DEBUT_MIN = LocalDate.of(1900, 1, 1);

    private final EntityManager em;

    public StatistiquesDetailRepository(EntityManager em) {
        this.em = em;
    }

    private TypedQuery<Object[]> requete(String jpql, LocalDate debut, LocalDate fin) {
        return em.createQuery(jpql, Object[].class).setParameter("terminee", StatutPartie.TERMINEE)
                .setParameter("debut", debut == null ? DEBUT_MIN : debut).setParameter("fin", fin);
    }

    private static long nombre(Object valeur) {
        return valeur == null ? 0 : ((Number) valeur).longValue();
    }

    /** Parties et victoires de chaque joueur non anonymisé ayant joué au jeu sur la période. */
    public List<ResultatJoueurJeu> joueursDuJeu(Long jeuId, LocalDate debut, LocalDate fin) {
        return requete("select j.id, j.nom, count(pa), sum(case when pa.gagnant = true then 1 else 0 end) "
                + "from Participation pa join pa.partie p join pa.joueur j "
                + "where p.statut = :terminee and p.jeu.id = :jeu and j.anonymise = false "
                + "and p.datePartie between :debut and :fin group by j.id, j.nom", debut, fin)
                .setParameter("jeu", jeuId).getResultList().stream()
                .map(l -> new ResultatJoueurJeu((Long) l[0], (String) l[1], nombre(l[2]), nombre(l[3]))).toList();
    }

    public long totalParties(Long jeuId, LocalDate debut, LocalDate fin) {
        return nombre(em.createQuery("select count(p) from Partie p where p.statut = :terminee and p.jeu.id = :jeu "
                + "and p.datePartie between :debut and :fin", Long.class)
                .setParameter("terminee", StatutPartie.TERMINEE).setParameter("jeu", jeuId)
                .setParameter("debut", debut == null ? DEBUT_MIN : debut).setParameter("fin", fin)
                .getSingleResult());
    }

    /** Plus haut score saisi ; à égalité, la partie la plus récente. */
    public Optional<ScoreRecord> recordScore(Long jeuId, LocalDate debut, LocalDate fin) {
        return requete("select pa.score, j.nom, p.datePartie from Participation pa join pa.partie p "
                + "join pa.joueur j where p.statut = :terminee and p.jeu.id = :jeu and pa.score is not null "
                + "and p.datePartie between :debut and :fin order by pa.score desc, p.datePartie desc, j.nom",
                debut, fin).setParameter("jeu", jeuId).setMaxResults(1).getResultList().stream()
                .map(l -> new ScoreRecord(((Number) l[0]).intValue(), (String) l[1], (LocalDate) l[2]))
                .findFirst();
    }

    public List<StatistiquesGlobalesRepository.JourCompte> partiesParJour(Long jeuId, LocalDate debut,
            LocalDate fin) {
        return requete("select p.datePartie, count(p) from Partie p where p.statut = :terminee and p.jeu.id = :jeu "
                + "and p.datePartie between :debut and :fin group by p.datePartie", debut, fin)
                .setParameter("jeu", jeuId).getResultList().stream()
                .map(l -> new StatistiquesGlobalesRepository.JourCompte((LocalDate) l[0], nombre(l[1]))).toList();
    }

    /** Parties et victoires d'un joueur dans chaque jeu joué sur la période. */
    public List<ResultatJeuJoueur> jeuxDuJoueur(Long joueurId, LocalDate debut, LocalDate fin) {
        return requete("select g.id, g.nom, g.cooperatif, count(pa), "
                + "sum(case when pa.gagnant = true then 1 else 0 end) "
                + "from Participation pa join pa.partie p join p.jeu g "
                + "where p.statut = :terminee and pa.joueur.id = :joueur and p.datePartie between :debut and :fin "
                + "group by g.id, g.nom, g.cooperatif", debut, fin)
                .setParameter("joueur", joueurId).getResultList().stream()
                .map(l -> new ResultatJeuJoueur((Long) l[0], (String) l[1], (Boolean) l[2], nombre(l[3]),
                        nombre(l[4])))
                .toList();
    }

    /** Jeux dont le nom contient le texte, sans tenir compte de la casse. */
    public List<JeuTrouve> rechercherJeux(String texte, int limite) {
        String motif = "%" + texte.toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_") + "%";
        return em.createQuery("select j.id, j.nom from Jeu j where lower(j.nom) like :motif escape '\\' "
                + "order by lower(j.nom), j.id", Object[].class).setParameter("motif", motif)
                .setMaxResults(limite).getResultList().stream()
                .map(l -> new JeuTrouve((Long) l[0], (String) l[1])).toList();
    }
}
