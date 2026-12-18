package com.alexgit95.ludalex.parties;

/** Fusion de lieux refusée (sélection vide, nom canonique invalide, lieu source inconnu). */
public class LieuInvalideException extends RuntimeException {

    public LieuInvalideException(String message) {
        super(message);
    }
}
