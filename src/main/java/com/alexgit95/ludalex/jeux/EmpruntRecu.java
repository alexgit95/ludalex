package com.alexgit95.ludalex.jeux;

import java.time.LocalDate;

import com.alexgit95.ludalex.donnees.ChangementDonnees;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Prêt reçu d'un tiers ; en cours tant que la date de retour est vide. */
@Entity
@EntityListeners(ChangementDonnees.class)
@Table(name = "emprunt_recu", indexes = @Index(name = "idx_emprunt_recu_jeu", columnList = "jeu_id"))
public class EmpruntRecu {

    public static final int PRETEUR_MAX = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jeu_id", nullable = false)
    private Jeu jeu;

    @Column(nullable = false, length = PRETEUR_MAX)
    private String preteur;

    @Column(name = "date_pret", nullable = false)
    private LocalDate datePret;

    @Column(name = "date_retour")
    private LocalDate dateRetour;

    protected EmpruntRecu() {
    }

    public EmpruntRecu(Jeu jeu, String preteur, LocalDate datePret) {
        this.jeu = jeu;
        this.preteur = preteur;
        this.datePret = datePret;
    }

    public Long getId() {
        return id;
    }

    public String getPreteur() {
        return preteur;
    }

    public LocalDate getDatePret() {
        return datePret;
    }

    public LocalDate getDateRetour() {
        return dateRetour;
    }

    public void clore(LocalDate dateRetour) {
        this.dateRetour = dateRetour;
    }

    public boolean estEnCours() {
        return dateRetour == null;
    }
}