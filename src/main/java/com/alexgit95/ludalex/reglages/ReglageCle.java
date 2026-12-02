package com.alexgit95.ludalex.reglages;

import java.util.List;
import java.util.Optional;

/**
 * Catalogue des réglages connus : clé stockée, thème, libellé, explication, unité, valeur par défaut et bornes
 * (entiers positifs ; un réglage booléen vaut 0 ou 1).
 */
public enum ReglageCle {

    JEU_DORMANT_MOIS("statistiques.jeu-dormant-mois", Groupe.STATISTIQUES, "Jeu dormant : mois sans partie",
            "Un jeu sans aucune partie depuis ce nombre de mois est signalé comme dormant dans le tableau de bord.",
            "mois", 6, 1, 120, false),
    CLASSEMENT_PARTIES_MIN("statistiques.classement-parties-min", Groupe.STATISTIQUES,
            "Classement : nombre minimal de parties",
            "Nombre minimal de parties jouées pour qu'un joueur ou un jeu figure dans les classements de taux de victoire.",
            "parties", 5, 1, 1000, false),
    PRET_LONG_JOURS("statistiques.pret-long-jours", Groupe.STATISTIQUES, "Prêt long : nombre de jours",
            "Un prêt non rendu depuis ce nombre de jours est signalé comme prêt long dans les statistiques.",
            "jours", 30, 1, 3650, false),
    VIDEO_EXTRAIT_MINUTES("affichage.video-extrait-minutes", Groupe.VEILLE_VIDEO,
            "Veille vidéo : durée d'un extrait (minutes)",
            "En veille, durée de lecture effective d'une vidéo avant de revenir à l'écran de veille ; la lecture "
                    + "reprend ensuite selon le réglage de reprise.",
            "minutes", 10, 1, 120, false),
    VIDEO_VEILLE_MINUTES("affichage.video-veille-minutes", Groupe.VEILLE_VIDEO,
            "Veille vidéo : durée de la veille entre deux extraits (minutes)",
            "Durée pendant laquelle l'écran de veille (dernières parties et QR de lancement) reste affiché entre "
                    + "deux extraits vidéo.",
            "minutes", 1, 1, 60, false),
    VIDEO_REPRISE_SUIVANTE("affichage.video-reprise-suivante", Groupe.VEILLE_VIDEO,
            "Au retour de la vidéo",
            "Veille et partie. Comportement quand la vidéo revient après la veille ou après une partie.",
            "", 0, 0, 2, false,
            new Choix("Reprendre", "la vidéo interrompue reprend à sa position."),
            new Choix("Suivante", "la vidéo interrompue est abandonnée, la suivante de la playlist démarre depuis "
                    + "son début."),
            new Choix("Tour de playlist", "la suivante démarre, et chaque vidéo reprend là où elle s'était arrêtée "
                    + "quand le tour de playlist revient sur elle ; une vidéo terminée repart du début.")),
    VIDEO_FONDU_SECONDES("affichage.video-fondu-secondes", Groupe.VEILLE_VIDEO,
            "Fondu audio et vidéo des vidéos (secondes)",
            "Veille et partie. Durée du fondu progressif du volume et de l'image à l'ouverture d'une vidéo et avant "
                    + "chaque coupure (fin d'extrait, fin de vidéo, début, pause ou fin de partie). 0 désactive le "
                    + "fondu.",
            "secondes", 2, 0, 10, false),
    PARTIE_VIDEO_EXTRAIT_MINUTES("affichage.partie-video-extrait-minutes", Groupe.PARTIE_EN_COURS,
            "Durée d'un extrait vidéo pendant une partie (minutes)",
            "Pendant une partie en cours, durée de lecture effective d'une vidéo avant de passer à l'intermède "
                    + "(écrans de la partie).",
            "minutes", 10, 1, 120, false),
    PARTIE_INTERMEDE_TOURS("affichage.partie-intermede-tours", Groupe.PARTIE_EN_COURS,
            "Intermède entre deux extraits (tours de rotation)",
            "Nombre de tours complets de la rotation de partie (confrontation, historique du jeu, historique "
                    + "global, 10 secondes par vue) affichés entre deux extraits. Une vue d'historique vide est "
                    + "sautée : un tour peut alors durer moins de 30 secondes.",
            "tours", 2, 1, 10, false),
    PARTIE_SON_ACTIF("affichage.partie-son-actif", Groupe.PARTIE_EN_COURS, "Son des vidéos pendant une partie",
            "Coché : les vidéos sont lues avec leur son pendant une partie. Décoché : lecture muette. La veille "
                    + "n'est pas concernée.",
            "", 0, 0, 1, true),
    PARTIE_QR_TAILLE_POURCENT("affichage.partie-qr-taille-pourcent", Groupe.PARTIE_EN_COURS,
            "Taille du QR de fin de partie en surimpression (%)",
            "Côté du petit QR superposé à la vidéo, en pourcentage de la plus petite dimension de l'écran. "
                    + "Repères : environ 22 sur une tablette de 10 pouces scannée à 10 cm, environ 16 sur une télévision "
                    + "de 40 pouces scannée de 50 cm à 1 m.",
            "%", 20, 10, 60, false),
    PARTIE_QR_VISIBLE_SECONDES("affichage.partie-qr-visible-secondes", Groupe.PARTIE_EN_COURS,
            "QR en surimpression : durée visible (secondes)",
            "Pendant la vidéo d'une partie, durée pendant laquelle le petit QR est affiché à chaque apparition.",
            "secondes", 5, 1, 60, false),
    PARTIE_QR_CACHE_SECONDES("affichage.partie-qr-cache-secondes", Groupe.PARTIE_EN_COURS,
            "QR en surimpression : durée cachée (secondes)",
            "Pendant la vidéo d'une partie, durée pendant laquelle le petit QR est masqué entre deux apparitions. "
                    + "0 le laisse affiché en permanence.",
            "secondes", 15, 0, 300, false);

    /** Une valeur possible d'un réglage à choix (la valeur stockée est son rang), avec son explication. */
    public record Choix(String libelle, String explication) {
    }

    /** Thème d'affichage des réglages dans l'administration. */
    public enum Groupe {
        STATISTIQUES("Statistiques"), VEILLE_VIDEO("Veille vidéo"), PARTIE_EN_COURS("Partie en cours");

        private final String titre;

        Groupe(String titre) {
            this.titre = titre;
        }

        public String titre() {
            return titre;
        }
    }

    private final String cle;
    private final Groupe groupe;
    private final String libelle;
    private final String description;
    private final String unite;
    private final int defaut;
    private final int min;
    private final int max;
    private final boolean booleen;
    private final List<Choix> choix;

    ReglageCle(String cle, Groupe groupe, String libelle, String description, String unite, int defaut, int min,
            int max, boolean booleen, Choix... choix) {
        this.cle = cle;
        this.groupe = groupe;
        this.libelle = libelle;
        this.description = description;
        this.unite = unite;
        this.defaut = defaut;
        this.min = min;
        this.max = max;
        this.booleen = booleen;
        this.choix = List.of(choix);
    }

    /** Valeurs possibles d'un réglage saisi par une liste de choix (vide pour un nombre ou une case à cocher). */
    public List<Choix> choix() {
        return choix;
    }

    public String cle() {
        return cle;
    }

    public Groupe groupe() {
        return groupe;
    }

    public String libelle() {
        return libelle;
    }

    public String description() {
        return description;
    }

    public String unite() {
        return unite;
    }

    /** Vrai pour un réglage à deux états, stocké 0 ou 1 et saisi par une case à cocher. */
    public boolean booleen() {
        return booleen;
    }

    public int defaut() {
        return defaut;
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public static Optional<ReglageCle> depuisCle(String cle) {
        for (ReglageCle candidat : values()) {
            if (candidat.cle.equals(cle)) {
                return Optional.of(candidat);
            }
        }
        return Optional.empty();
    }

    /** Valeur entière dans les bornes, ou vide si le texte est absent, non numérique ou hors bornes. */
    public Optional<Integer> analyser(String valeur) {
        if (valeur == null || !valeur.strip().matches("[0-9]{1,9}")) {
            return Optional.empty();
        }
        int nombre = Integer.parseInt(valeur.strip());
        return nombre < min || nombre > max ? Optional.empty() : Optional.of(nombre);
    }
}
