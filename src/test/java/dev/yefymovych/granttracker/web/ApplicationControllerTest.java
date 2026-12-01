package dev.yefymovych.granttracker.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.dto.ApplicationCreateRequest;
import dev.yefymovych.granttracker.dto.ApplicationResponse;
import dev.yefymovych.granttracker.dto.PageResponse;
import dev.yefymovych.granttracker.exception.ConflictException;
import dev.yefymovych.granttracker.service.ApplicationService;

@WebMvcTest(ApplicationController.class)
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ApplicationService applicationService;

    private static ApplicationResponse response(long id, ApplicationStatus status) {
        return new ApplicationResponse(id, 1L, "Digital Skills Fund", "EUR", "Library coding club",
                new BigDecimal("20000.00"), "Sam Rivera", status, null, null, null);
    }

    @Test
    void createReturns201AndStartsAsDraft() throws Exception {
        when(applicationService.create(any(ApplicationCreateRequest.class))).thenReturn(response(5L, ApplicationStatus.DRAFT));
        String body = """
                {"programmeId": 1, "title": "Library coding club", "requestedAmount": 20000.00, "ownerName": "Sam Rivera"}
                """;

        mockMvc.perform(post("/api/applications").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void createWithoutRequiredFieldsGives400() throws Exception {
        mockMvc.perform(post("/api/applications").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.length()").value(4));
    }

    @Test
    void illegalTransitionGivesA409ProblemDetail() throws Exception {
        when(applicationService.transition(eq(5L), eq(ApplicationStatus.APPROVED)))
                .thenThrow(new ConflictException("Illegal status transition DRAFT -> APPROVED. Allowed from DRAFT: [IN_REVIEW, WITHDRAWN]"));

        mockMvc.perform(post("/api/applications/5/transitions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"targetStatus\": \"APPROVED\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("Illegal status transition DRAFT -> APPROVED. Allowed from DRAFT: [IN_REVIEW, WITHDRAWN]"));
    }

    @Test
    void validTransitionReturnsTheUpdatedApplication() throws Exception {
        when(applicationService.transition(5L, ApplicationStatus.IN_REVIEW)).thenReturn(response(5L, ApplicationStatus.IN_REVIEW));

        mockMvc.perform(post("/api/applications/5/transitions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"targetStatus\": \"IN_REVIEW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));
    }

    @Test
    void unknownTargetStatusGives400() throws Exception {
        mockMvc.perform(post("/api/applications/5/transitions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"targetStatus\": \"FINISHED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }

    @Test
    void searchPassesFiltersAndPagingToTheServiceAndReturnsAPageEnvelope() throws Exception {
        when(applicationService.search(ApplicationStatus.DRAFT, 1L, "Sam Rivera", 2, 5))
                .thenReturn(new PageResponse<>(List.of(response(9L, ApplicationStatus.DRAFT)), 2, 5, 11, 3));

        mockMvc.perform(get("/api/applications")
                        .param("status", "DRAFT").param("programmeId", "1").param("owner", "Sam Rivera")
                        .param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(9))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void searchUsesDefaultsWhenNoParametersAreGiven() throws Exception {
        when(applicationService.search(null, null, null, 0, 20)).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/applications")).andExpect(status().isOk());

        verify(applicationService).search(null, null, null, 0, 20);
    }

    @Test
    void searchRejectsAnOutOfRangePageSize() throws Exception {
        mockMvc.perform(get("/api/applications").param("size", "1000"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.errors[0].field").value("size"));
    }

    @Test
    void searchRejectsAnUnknownStatusFilter() throws Exception {
        mockMvc.perform(get("/api/applications").param("status", "FINISHED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid parameter"));
    }
}
