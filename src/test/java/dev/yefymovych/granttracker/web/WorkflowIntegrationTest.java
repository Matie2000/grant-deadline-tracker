package dev.yefymovych.granttracker.web;

import static dev.yefymovych.granttracker.Fixtures.FIXED_CLOCK;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import dev.yefymovych.granttracker.repository.FundingProgrammeRepository;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository;

/**
 * Whole application (controllers, services, JPA, Flyway, H2) driven through HTTP.
 * The clock is fixed at 2026-06-15 so deadline rules are deterministic.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:integration-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class WorkflowIntegrationTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return FIXED_CLOCK;
        }
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private GrantApplicationRepository applicationRepository;
    @Autowired
    private FundingProgrammeRepository programmeRepository;

    @BeforeEach
    void emptyDatabase() {
        applicationRepository.deleteAll();
        programmeRepository.deleteAll();
    }

    private long createProgramme(String deadline) throws Exception {
        String body = """
                {"name": "Digital Skills Fund", "donor": "Example Foundation", "maxAmount": 80000.00,
                 "currency": "EUR", "applicationDeadline": "%s"}
                """.formatted(deadline);
        String response = mockMvc.perform(post("/api/programmes").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private long createApplication(long programmeId) throws Exception {
        String body = """
                {"programmeId": %d, "title": "Library coding club", "requestedAmount": 20000.00, "ownerName": "Sam Rivera",
                 "internalDeadline": "2026-06-20"}
                """.formatted(programmeId);
        String response = mockMvc.perform(post("/api/applications").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private void transition(long applicationId, String target, int expectedStatus) throws Exception {
        mockMvc.perform(post("/api/applications/" + applicationId + "/transitions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"targetStatus\": \"" + target + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void applicationTravelsThroughTheWholeWorkflowAndShowsUpInTheStatistics() throws Exception {
        long programmeId = createProgramme("2026-06-30");
        long applicationId = createApplication(programmeId);

        mockMvc.perform(put("/api/applications/" + applicationId).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Library coding club (revised)", "requestedAmount": 18000.00, "ownerName": "Sam Rivera"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Library coding club (revised)"))
                .andExpect(jsonPath("$.status").value("DRAFT"));

        transition(applicationId, "SUBMITTED", 409);   // review cannot be skipped
        transition(applicationId, "IN_REVIEW", 200);
        transition(applicationId, "SUBMITTED", 200);
        transition(applicationId, "APPROVED", 200);
        transition(applicationId, "WITHDRAWN", 409);   // approved is final

        mockMvc.perform(get("/api/applications/" + applicationId))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.submittedAt").value("2026-06-15T10:00:00Z"));

        mockMvc.perform(get("/api/applications").param("status", "APPROVED").param("owner", "sam rivera"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].programmeName").value("Digital Skills Fund"));

        mockMvc.perform(get("/api/stats/summary"))
                .andExpect(jsonPath("$.applicationsByStatus.APPROVED").value(1))
                .andExpect(jsonPath("$.applicationsByStatus.DRAFT").value(0))
                .andExpect(jsonPath("$.amountsByCurrency[0].currency").value("EUR"))
                .andExpect(jsonPath("$.amountsByCurrency[0].totalRequested").value(18000.00))
                .andExpect(jsonPath("$.amountsByCurrency[0].totalApproved").value(18000.00));
    }

    @Test
    void submissionAfterTheProgrammeDeadlineIsRefusedWith409() throws Exception {
        long programmeId = createProgramme("2026-06-10");   // five days before the fixed "today"
        long applicationId = createApplication(programmeId);
        transition(applicationId, "IN_REVIEW", 200);

        mockMvc.perform(post("/api/applications/" + applicationId + "/transitions")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"targetStatus\": \"SUBMITTED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("2026-06-10")));

        mockMvc.perform(get("/api/applications/" + applicationId))
                .andExpect(jsonPath("$.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.submittedAt").doesNotExist());
        transition(applicationId, "WITHDRAWN", 200);   // withdrawing is still possible
    }
}
