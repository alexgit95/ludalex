package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class LienYoutubeTest {
    @Test
    void normaliseLesLiensYoutubePrisEnCharge() {
        assertThat(LienYoutube.identifiant("https://www.youtube.com/watch?v=abcdefghijk&t=60"))
                .isEqualTo("abcdefghijk");
        assertThat(LienYoutube.identifiant("https://youtu.be/abcdefghijk")) .isEqualTo("abcdefghijk");
        assertThat(LienYoutube.identifiant("https://youtube.com/shorts/abcdefghijk")) .isEqualTo("abcdefghijk");
        assertThat(LienYoutube.identifiant("https://www.youtube-nocookie.com/embed/abcdefghijk"))
                .isEqualTo("abcdefghijk");
    }

    @Test
    void refuseLesHotesProtocolesEtIdentifiantsNonAutorises() {
        for (String valeur : new String[] { "http://youtube.com/watch?v=abcdefghijk",
                "https://youtube.com.example.org/watch?v=abcdefghijk", "https://youtube.com@evil.example/watch?v=abcdefghijk",
                "https://youtube.com:444/watch?v=abcdefghijk", "https://youtu.be/short",
                "https://youtube.com/watch?v=abcdefghijk&v=12345678901", "https://youtube.com/watch?v=%ZZ" }) {
            assertThatThrownBy(() -> LienYoutube.identifiant(valeur)).isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> LienYoutube.identifiant(null)).isInstanceOf(IllegalArgumentException.class);
    }
}