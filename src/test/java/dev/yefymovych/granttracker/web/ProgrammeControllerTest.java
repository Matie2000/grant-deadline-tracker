package dev.yefymovych.granttracker.web;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.yefymovych.granttracker.domain.ProgrammeStatus;
import dev.yefymovych.granttracker.dto.ProgrammeRequest;
import dev.yefymovych.granttracker.dto.ProgrammeResponse;
import dev.yefymovych.granttracker.exception.ConflictException;
import dev.yefymovych.granttracker.exception.NotFoundException;
import dev.yefymovych.granttracker.service.ProgrammeService;

@WebMvcTest(ProgrammeController.class)
class ProgrammeControllerTest {

    private static final String VALID_BODY = """
            {"name": "Digital Skills Fund", "donor": "Example Foundation", "url": "https://example.org/fund",
             "maxAmount": 50000.00, "currency": "EUR", "applicationDeadline": "2027-03-31"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProgrammeService programmeService;

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        when(programmeService.create(any(ProgrammeRequest.class))).thenReturn(new ProgrammeResponse(
                7L, "Digital Skills Fund", "Example Foundation", "https://example.org/fund",
                new BigDecimal("50000.00"), "EUR", LocalDate.of(2027, 3, 31), ProgrammeStatus.OPEN));

        mockMvc.perform(post("/api/programmes").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/programmes/7")))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.applicationDeadline").value("2027-03-31"));
    }

    @Test
    void invalidBodyGivesAProblemDetailListingEveryBadField() throws Exception {
        String body = """
                {"name": " ", "donor": "Example Foundation", "maxAmount": -5, "currency": "euro"}
                """;

        mockMvc.perform(post("/api/programmes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors[*].field",
                        containsInAnyOrder("name", "maxAmount", "currency", "applicationDeadline")));
    }

    @Test
    void malformedJsonGivesA400ProblemDetail() throws Exception {
        mockMvc.perform(post("/api/programmes").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }

    @Test
    void unknownProgrammeGivesA404ProblemDetail() throws Exception {
        when(programmeService.get(42L)).thenThrow(new NotFoundException("Funding programme 42 not found"));

        mockMvc.perform(get("/api/programmes/42"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Funding programme 42 not found"));
    }

    @Test
    void deletingAProgrammeWithApplicationsGivesA409ProblemDetail() throws Exception {
        doThrow(new ConflictException("Programme 3 still has applications"))
                .when(programmeService).delete(3L);

        mockMvc.perform(delete("/api/programmes/3"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("Programme 3 still has applications"));
    }
}
