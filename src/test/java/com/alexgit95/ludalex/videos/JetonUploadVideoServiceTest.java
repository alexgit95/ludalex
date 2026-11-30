package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class JetonUploadVideoServiceTest {
    private static final Instant MAINTENANT = Instant.parse("2026-11-30T12:00:00Z");
    private final JetonUploadVideoRepository jetons = mock(JetonUploadVideoRepository.class);
    private final JetonUploadVideoService service = new JetonUploadVideoService(jetons,
            Clock.fixed(MAINTENANT, ZoneOffset.UTC));

    @Test
    void emetUnJetonDe256BitsEtNeStockeQueSonEmpreinte() {
        String clair = service.generer(" Film ", "MP4");
        ArgumentCaptor<JetonUploadVideo> capture = ArgumentCaptor.forClass(JetonUploadVideo.class);
        verify(jetons).save(capture.capture());
        assertThat(clair).matches("[A-Za-z0-9_-]{43}");
        assertThat(capture.getValue().getEmpreinte()).isEqualTo(JetonUploadVideoService.empreinte(clair))
                .doesNotContain(clair);
        assertThat(capture.getValue().getExpireLe()).isEqualTo(MAINTENANT.plusSeconds(300));
        assertThat(capture.getValue().getNom()).isEqualTo("Film");
        assertThat(capture.getValue().getFormat()).isEqualTo("mp4");
    }

    @Test
    void refuseLesParametresInvalidesEtLesJetonsMalFormes() {
        assertThatThrownBy(() -> service.generer("", "mp4")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.generer("Film", "html")).isInstanceOf(IllegalArgumentException.class);
        assertThat(service.reserver(null)).isEmpty();
        assertThat(service.reserver("invalide")).isEmpty();
        verify(jetons, never()).reserver(any(), any());
    }

    @Test
    void retourneLeDepotUniquementApresReservationAtomique() {
        String clair = "A".repeat(43);
        String empreinte = JetonUploadVideoService.empreinte(clair);
        when(jetons.reserver(empreinte, MAINTENANT)).thenReturn(1, 0);
        when(jetons.findByEmpreinte(empreinte))
                .thenReturn(Optional.of(new JetonUploadVideo(empreinte, "Film", "mp4", MAINTENANT.plusSeconds(30))));
        assertThat(service.reserver(clair)).contains(new JetonUploadVideoService.Depot("Film", "mp4"));
        assertThat(service.reserver(clair)).isEmpty();
    }
}