package com.alexgit95.ludalex.videos;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JetonUploadVideoService {
    private static final Pattern FORMAT_JETON = Pattern.compile("^[A-Za-z0-9_-]{43}$");
    private static final Duration VALIDITE = Duration.ofMinutes(5);
    private final JetonUploadVideoRepository jetons;
    private final Clock horloge;
    private final SecureRandom aleatoire = new SecureRandom();

    public record Depot(String nom, String format) { }

    public JetonUploadVideoService(JetonUploadVideoRepository jetons, Clock horloge) {
        this.jetons = jetons;
        this.horloge = horloge;
    }

    @Transactional
    public String generer(String nom, String format) {
        String nomValide = nom == null ? "" : nom.trim();
        String extension = format == null ? "" : format.toLowerCase(Locale.ROOT);
        if (nomValide.isEmpty() || nomValide.length() > 200
                || (!extension.equals("mp4") && !extension.equals("webm"))) {
            throw new IllegalArgumentException("Nom ou format vidéo invalide");
        }
        Instant maintenant = Instant.now(horloge);
        jetons.supprimerExpires(maintenant);
        byte[] octets = new byte[32];
        aleatoire.nextBytes(octets);
        String clair = Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
        jetons.save(new JetonUploadVideo(empreinte(clair), nomValide, extension, maintenant.plus(VALIDITE)));
        return clair;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<Depot> reserver(String clair) {
        if (clair == null || !FORMAT_JETON.matcher(clair).matches()) {
            return Optional.empty();
        }
        String empreinte = empreinte(clair);
        if (jetons.reserver(empreinte, Instant.now(horloge)) != 1) {
            return Optional.empty();
        }
        return jetons.findByEmpreinte(empreinte).map(jeton -> new Depot(jeton.getNom(), jeton.getFormat()));
    }

    static String empreinte(String clair) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(clair.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}