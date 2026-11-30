package com.alexgit95.ludalex.sauvegarde;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest(properties = "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect")
class JournalRestaurationTest {
    @Autowired private JournalRestaurationRepository journaux;

    @Test
    void persisteEtSupprimeUnMarqueurDeCommit() {
        String id = UUID.randomUUID().toString();
        journaux.saveAndFlush(new JournalRestauration(id));
        assertThat(journaux.existsById(id)).isTrue();
        journaux.deleteById(id);
        journaux.flush();
        assertThat(journaux.existsById(id)).isFalse();
    }
}