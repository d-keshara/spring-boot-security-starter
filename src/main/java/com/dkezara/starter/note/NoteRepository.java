package com.dkezara.starter.note;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Every search includes the owner, so one person cannot reach another person's notes. */
public interface NoteRepository extends JpaRepository<Note, Long> {
    List<Note> findTop100ByOwnerIdOrderByIdDesc(Long ownerId);
    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);
    void deleteByOwnerId(Long ownerId);
}
