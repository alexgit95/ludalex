package com.alexgit95.ludalex.videos;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:jetons-video;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
class JetonUploadVideoIntegrationTest {
    @Autowired private JetonUploadVideoService service;
    @Autowired private JetonUploadVideoRepository jetons;

    @Test
    void autoriseUneSeuleReservationConcurrente() throws Exception {
        String clair = service.generer("Film", "mp4");
        CountDownLatch depart = new CountDownLatch(1);
        try (var executeur = Executors.newFixedThreadPool(2)) {
            var premiere = executeur.submit(() -> {
                depart.await();
                return service.reserver(clair).isPresent();
            });
            var seconde = executeur.submit(() -> {
                depart.await();
                return service.reserver(clair).isPresent();
            });
            depart.countDown();
            assertThat(java.util.List.of(premiere.get(), seconde.get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(service.reserver(clair)).isEmpty();
    }

    @Test
    void refuseUnJetonExpireEtUnJetonInconnu() {
        String clair = "A".repeat(43);
        jetons.saveAndFlush(new JetonUploadVideo(JetonUploadVideoService.empreinte(clair), "Film", "webm",
                Instant.now().minusSeconds(10)));
        assertThat(service.reserver(clair)).isEmpty();
        assertThat(service.reserver("B".repeat(43))).isEmpty();
    }
}