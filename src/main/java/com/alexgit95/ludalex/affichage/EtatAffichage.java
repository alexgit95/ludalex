package com.alexgit95.ludalex.affichage;

import java.util.List;

import com.alexgit95.ludalex.joueurs.Joueur;
import com.alexgit95.ludalex.parties.VuePartie;
import com.alexgit95.ludalex.reglages.ReglageCle;

/**
 * État de l'écran. {@code signature} change dès que l'affichage doit changer : l'écran ne remplace son contenu
 * que dans ce cas (sans quoi le diaporama redémarrerait à chaque interrogation). Les durées du cycle vidéo
 * ne sont significatives qu'en veille ; {@code partie} porte les paramètres de la vidéo pendant une partie en cours.
 */
public record EtatAffichage(Type type, VuePartie vue, String qrSvg, List<Joueur> vainqueurs, boolean defaite,
        List<String> images, String signature, int extraitMinutes, int veilleMinutes, boolean videosActives,
        String reprise, int fonduSecondes, ParametresPartie partie) {

    /** Modes de reprise de la vidéo transmis à l'écran, dans l'ordre des valeurs du réglage. */
    private static final List<String> MODES_REPRISE = List.of("reprendre", "suivante", "tour");

    /** Mode de reprise correspondant à la valeur du réglage (repli sur {@code reprendre}). */
    public static String modeReprise(int valeur) {
        return valeur >= 0 && valeur < MODES_REPRISE.size() ? MODES_REPRISE.get(valeur) : MODES_REPRISE.get(0);
    }

    /** Réglages de la diffusion vidéo pendant une partie en cours. */
    public record ParametresPartie(int extraitMinutes, int intermedeTours, boolean son, int qrTaillePourcent,
            int qrVisibleSecondes, int qrCacheSecondes) {

        /** Valeurs par défaut des réglages, pour les états construits sans paramètres explicites. */
        public static ParametresPartie defauts() {
            return new ParametresPartie(ReglageCle.PARTIE_VIDEO_EXTRAIT_MINUTES.defaut(),
                    ReglageCle.PARTIE_INTERMEDE_TOURS.defaut(), ReglageCle.PARTIE_SON_ACTIF.defaut() == 1,
                    ReglageCle.PARTIE_QR_TAILLE_POURCENT.defaut(), ReglageCle.PARTIE_QR_VISIBLE_SECONDES.defaut(),
                    ReglageCle.PARTIE_QR_CACHE_SECONDES.defaut());
        }

        /** Fragment de signature : tout changement doit remplacer l'écran ouvert. */
        public String signature() {
            return extraitMinutes + ":" + intermedeTours + ":" + son + ":" + qrTaillePourcent + ":"
                    + qrVisibleSecondes + ":" + qrCacheSecondes;
        }
    }

    public EtatAffichage(Type type, VuePartie vue, String qrSvg, List<Joueur> vainqueurs, boolean defaite,
            List<String> images, String signature, int extraitMinutes, int veilleMinutes, boolean videosActives,
            String reprise, int fonduSecondes) {
        this(type, vue, qrSvg, vainqueurs, defaite, images, signature, extraitMinutes, veilleMinutes, videosActives,
                reprise, fonduSecondes, ParametresPartie.defauts());
    }

    public EtatAffichage(Type type, VuePartie vue, String qrSvg, List<Joueur> vainqueurs, boolean defaite,
            List<String> images, String signature, int extraitMinutes, int veilleMinutes) {
        this(type, vue, qrSvg, vainqueurs, defaite, images, signature, extraitMinutes, veilleMinutes, false, "reprendre",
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
