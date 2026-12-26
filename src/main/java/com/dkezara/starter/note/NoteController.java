package com.dkezara.starter.note;

import com.dkezara.starter.auth.CurrentUser;
import com.dkezara.starter.error.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    public record NewNote(@NotBlank @Size(max = 2000) String text) { }

    public record NoteView(Long id, String text) { }

    private final NoteRepository notes;

    NoteController(NoteRepository notes) {
        this.notes = notes;
    }

    @GetMapping
    public List<NoteView> list(@AuthenticationPrincipal CurrentUser me) {
        return notes.findTop100ByOwnerIdOrderByIdDesc(me.id()).stream().map(NoteController::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteView create(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody NewNote request) {
        return view(notes.save(new Note(me.id(), request.text())));
    }

    @GetMapping("/{id}")
    public NoteView get(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        return view(find(me, id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id) {
        notes.delete(find(me, id));
    }

    /** Another person's note gives the same 404 as a missing one, so IDs reveal nothing. */
    private Note find(CurrentUser me, Long id) {
        return notes.findByIdAndOwnerId(id, me.id())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found."));
    }

    private static NoteView view(Note note) {
        return new NoteView(note.getId(), note.getText());
    }
}
