package com.dkezara.starter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dkezara.starter.note.NoteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ExtendWith(OutputCaptureExtension.class)
class UnexpectedErrorTest extends ApiTest {

    @MockitoBean
    private NoteRepository notes;

    @Test
    void theCallerGetsANumberAndTheLogGetsTheDetails(CapturedOutput output) throws Exception {
        when(notes.findTop100ByOwnerIdOrderByIdDesc(any())).thenThrow(new IllegalStateException("secret database detail"));
        var result = get("/api/notes", newUserToken()).andExpect(status().isInternalServerError())
            .andExpect(content().string(not(containsString("secret database detail"))));
        String id = read(result, "$.errorId");
        assertThat(output.getAll()).contains(id).contains("secret database detail");
    }
}
