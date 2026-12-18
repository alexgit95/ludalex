package com.alexgit95.ludalex.parties;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alexgit95.ludalex.donnees.ChangementDonnees;
import com.alexgit95.ludalex.parties.PartieRepository.LieuCompte;

/** Administration des lieux : consultation et fusion de libellés exacts vers un nom canonique. */
@Service
@Transactional
public class LieuxService {

    /** Parties concernées par une fusion, pour l'aperçu de confirmation. */
    public record ApercuFusion(List<String> sources, String canonique, long parties) {
    }

    private final PartieRepository parties;
    private final ApplicationEventPublisher publieur;

    public LieuxService(PartieRepository parties, ApplicationEventPublisher publieur) {
        this.parties = parties;
        this.publieur = publieur;
    }

    @Transactional(readOnly = true)
    public List<LieuCompte> lieux() {
        return parties.compterParLieu();
    }

    @Transactional(readOnly = true)
    public long partiesSansLieu() {
        return parties.compterSansLieu();
    }

    @Transactional(readOnly = true)
    public ApercuFusion apercu(List<String> sources, String canonique) {
        Set<String> exacts = sourcesValides(sources);
        return new ApercuFusion(List.copyOf(exacts), nomCanonique(canonique), parties.compterDansLieux(exacts));
    }

    /** Remplace les lieux sources par le nom canonique en une seule transaction ; retourne le nombre de parties. */
    public int fusionner(List<String> sources, String canonique) {
        Set<String> exacts = sourcesValides(sources);
        String nom = nomCanonique(canonique);
        int modifiees = parties.remplacerLieux(exacts, nom);
        if (modifiees > 0) {
            // La mise à jour en lot ne passe pas par les écouteurs JPA : on invalide le cache explicitement.
            ChangementDonnees.signaler(publieur);
        }
        return modifiees;
    }

    private Set<String> sourcesValides(List<String> sources) {
        Set<String> exacts = new LinkedHashSet<>();
        if (sources != null) {
            sources.stream().filter(lieu -> lieu != null && !lieu.isBlank()).forEach(exacts::add);
        }
        if (exacts.isEmpty()) {
            throw new LieuInvalideException("Sélectionnez au moins un lieu à fusionner");
        }
        Set<String> connus = new LinkedHashSet<>();
        parties.compterParLieu().forEach(lieu -> connus.add(lieu.lieu()));
        if (!connus.containsAll(exacts)) {
            throw new LieuInvalideException("Un des lieux sélectionnés n'existe plus");
        }
        return exacts;
    }

    private static String nomCanonique(String canonique) {
        String propre = canonique == null ? "" : canonique.trim();
        if (propre.isEmpty()) {
            throw new LieuInvalideException("Le nom du lieu est obligatoire");
        }
        if (propre.length() > Partie.LIEU_MAX) {
            throw new LieuInvalideException("Le lieu ne doit pas dépasser " + Partie.LIEU_MAX + " caractères");
        }
        return propre;
    }
}
