package com.alexgit95.ludalex.jeux;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EmpruntRecuService {

    private final JeuRepository jeux;
    private final EmpruntRecuRepository empruntsRecus;
    private final Clock horloge;

    public EmpruntRecuService(JeuRepository jeux, EmpruntRecuRepository empruntsRecus, Clock horloge) {
        this.jeux = jeux;
        this.empruntsRecus = empruntsRecus;
        this.horloge = horloge;
    }

    /** Le verrou sur le jeu sérialise les demandes de prêt reçu concurrentes. */
    public EmpruntRecu enregistrer(Long jeuId, String preteur, LocalDate datePret) {
        Jeu jeu = jeux.trouverPourMiseAJour(jeuId).orElseThrow(() -> new JeuIntrouvableException(jeuId));
        String nom = preteur == null ? "" : preteur.trim();
        if (nom.isEmpty()) {
            throw new EmpruntRecuInvalideException("Le nom du prêteur est obligatoire");
        }
        if (nom.length() > EmpruntRecu.PRETEUR_MAX) {
            throw new EmpruntRecuInvalideException(
                    "Le nom du prêteur ne doit pas dépasser " + EmpruntRecu.PRETEUR_MAX + " caractères");
        }
        if (empruntsRecus.trouverEnCours(jeuId).isPresent()) {
            throw new EmpruntRecuInvalideException("Ce jeu est déjà prêté à l'utilisateur");
        }
        return empruntsRecus.save(new EmpruntRecu(jeu, nom,
                datePret != null ? datePret : LocalDate.now(horloge)));
    }

    public EmpruntRecu retourner(Long jeuId, LocalDate dateRetour) {
        jeux.trouverPourMiseAJour(jeuId).orElseThrow(() -> new JeuIntrouvableException(jeuId));
        EmpruntRecu emprunt = empruntsRecus.trouverEnCours(jeuId)
                .orElseThrow(() -> new EmpruntRecuInvalideException("Ce jeu n'est pas prêté à l'utilisateur"));
        LocalDate retour = dateRetour != null ? dateRetour : LocalDate.now(horloge);
        if (retour.isBefore(emprunt.getDatePret())) {
            throw new EmpruntRecuInvalideException("La date de retour ne peut pas précéder la date de prêt");
        }
        emprunt.clore(retour);
        return empruntsRecus.save(emprunt);
    }

    @Transactional(readOnly = true)
    public List<EmpruntRecu> historique(Long jeuId) {
        return empruntsRecus.historique(jeuId);
    }
}