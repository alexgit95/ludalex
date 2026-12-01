package com.alexgit95.ludalex.videos;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

public final class LienYoutube {
    private static final Set<String> HOTES = Set.of("youtube.com", "www.youtube.com", "m.youtube.com",
            "youtube-nocookie.com", "www.youtube-nocookie.com");

    private LienYoutube() {
    }

    public static String identifiant(String valeur) {
        try {
            URI adresse = new URI(valeur == null ? "" : valeur.trim());
            String hote = adresse.getHost();
            if (!"https".equalsIgnoreCase(adresse.getScheme()) || hote == null || adresse.getUserInfo() != null
                    || (adresse.getPort() != -1 && adresse.getPort() != 443)) {
                throw invalide();
            }
            hote = hote.toLowerCase(Locale.ROOT);
            String chemin = adresse.getPath();
            String identifiant;
            if ("youtu.be".equals(hote)) {
                identifiant = chemin == null ? "" : chemin.replaceFirst("^/", "");
            } else if (HOTES.contains(hote) && "/watch".equals(chemin)) {
                String requete = adresse.getRawQuery();
                String[] valeurs = requete == null ? new String[0] : Arrays.stream(requete.split("&"))
                        .map(parametre -> parametre.split("=", 2))
                        .filter(parametre -> parametre.length == 2 && "v".equals(parametre[0]))
                        .map(parametre -> URLDecoder.decode(parametre[1], StandardCharsets.UTF_8))
                        .toArray(String[]::new);
                if (valeurs.length != 1) {
                    throw invalide();
                }
                identifiant = valeurs[0];
            } else if (HOTES.contains(hote) && chemin != null
                    && (chemin.startsWith("/embed/") || chemin.startsWith("/shorts/"))) {
                identifiant = chemin.substring(chemin.indexOf('/', 1) + 1);
            } else {
                throw invalide();
            }
            if (!identifiant.matches("[A-Za-z0-9_-]{11}")) {
                throw invalide();
            }
            return identifiant;
        } catch (URISyntaxException | IllegalArgumentException exception) {
            throw invalide();
        }
    }

    private static IllegalArgumentException invalide() {
        return new IllegalArgumentException("Lien YouTube invalide");
    }
}