package com.alexgit95.ludalex.sauvegarde;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "journal_restauration")
public class JournalRestauration {
    @Id
    @Column(length = 36)
    private String id;

    protected JournalRestauration() {
    }

    public JournalRestauration(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }
}