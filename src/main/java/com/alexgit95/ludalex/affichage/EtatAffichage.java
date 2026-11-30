package com.alexgit95.ludalex.affichage;

import java.util.List;

import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.parties.VuePartie;
import com.alexgit95.ludalex.reglages.ReglageCle;

/**
 * État de l'écran. {@code signature} change dès que l'affichage doit changer : l'écran ne remplace son contenu
 * que dans ce cas (sans quoi le diaporama redémarrerait à chaque interrogation). Les durées du cycle vidéo
 * ne sont significatives qu'en veille.
 */
public record EtatAffichage(Type type, VuePartie vue, String qrSvg, List<Joueur> vainqueurs, boolean defaite,
        List<String> images, String signature, int extraitMinutes, int veilleMinutes, boolean videosActives,
        boolean repriseSuivante, int fonduSecondes) {

    public EtatAffichage(Type type, VuePartie vue, String qrSvg, List<Joueur> vainqueurs, boolean defaite,
            List<String> images, String signature, int extraitMinutes, int veilleMinutes) {
        this(type, vue, qrSvg, vainqueurs, defaite, images, signature, extraitMinutes, veilleMinutes, false, false,
                ReglageCle.VIDEO_FONDU_SECONDES.defaut());
    }

    public EtatAffichage(Type type, VuePartie vue, String qrSvg, List<Joueur> vainqueurs, boolean defaite,
            List<String> images, String signature) {
        this(type, vue, qrSvg, vainqueurs, defaite, images, signature, ReglageCle.VIDEO_EXTRAIT_MINUTES.defaut(),
                ReglageCle.VIDEO_VEILLE_MINUTES.defaut());
    }

    public enum Type {
        EN_COURS, EN_PAUSE, VICTOIRE, VEILLE
    }

    /** Couleur de fond du jeu affiché, nulle en veille. */
    public String fond() {
        return vue == null ? null : vue.jeu().getCouleurFond();
    }

    /** Présentation des joueurs de la partie en cours, nulle en veille. */
    public PresentationJoueurs presentation() {
        return vue == null ? null : PresentationJoueurs.de(vue);
    }
}
