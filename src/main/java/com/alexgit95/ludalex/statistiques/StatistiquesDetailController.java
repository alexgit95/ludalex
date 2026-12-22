package com.alexgit95.ludalex.statistiques;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Vues « Par jeu » et « Par joueur » de l'onglet Statistiques ; la sélection et la période sont en paramètres. */
@Controller
@RequestMapping("/statistiques")
public class StatistiquesDetailController {

    private final StatistiquesJeuPeriodeService jeux;
    private final StatistiquesJoueurService joueurs;

    public StatistiquesDetailController(StatistiquesJeuPeriodeService jeux, StatistiquesJoueurService joueurs) {
        this.jeux = jeux;
        this.joueurs = joueurs;
    }

    @GetMapping("/jeux")
    public String parJeu(@RequestParam(required = false) Long jeu, @RequestParam(required = false) String q,
            @RequestParam(required = false) String periode, Model model) {
        PeriodeStatistiques choisie = PeriodeStatistiques.depuisCode(periode);
        model.addAttribute("periode", choisie);
        model.addAttribute("periodes", PeriodeStatistiques.values());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("resultats", jeux.rechercher(q));
        model.addAttribute("stats", jeu == null ? null : jeux.pourJeu(jeu, choisie).orElse(null));
        return "statistiques/par-jeu";
    }

    @GetMapping("/joueurs")
    public String parJoueur(@RequestParam(required = false) Long joueur,
            @RequestParam(required = false) String periode, Model model) {
        PeriodeStatistiques choisie = PeriodeStatistiques.depuisCode(periode);
        model.addAttribute("periode", choisie);
        model.addAttribute("periodes", PeriodeStatistiques.values());
        model.addAttribute("joueurs", joueurs.selectionnables());
        model.addAttribute("stats", joueur == null ? null : joueurs.pourJoueur(joueur, choisie).orElse(null));
        model.addAttribute("joueurChoisi", joueur);
        return "statistiques/par-joueur";
    }
}
