package com.dkezara.starter.note;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Sample data that belongs to one person. Replace it with your own. */
@Entity
@Table(name = "notes")
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 2000)
    private String text;

    protected Note() { } // needed by JPA

    Note(Long ownerId, String text) {
        this.ownerId = ownerId;
        this.text = text;
    }

    Long getId() { return id; }
    String getText() { return text; }
}
