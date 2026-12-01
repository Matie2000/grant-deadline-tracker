package dev.yefymovych.granttracker.web;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.dto.DeadlineItem;
import dev.yefymovych.granttracker.dto.SummaryResponse;
import dev.yefymovych.granttracker.dto.UpcomingDeadlinesResponse;
import dev.yefymovych.granttracker.service.DeadlineService;
import dev.yefymovych.granttracker.service.StatsService;

@WebMvcTest({DeadlineController.class, StatsController.class})
class DeadlineAndStatsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeadlineService deadlineService;
    @MockitoBean
    private StatsService statsService;

    @Test
    void upcomingDefaultsToThirtyDays() throws Exception {
        LocalDate today = LocalDate.of(2026, 6, 15);
        when(deadlineService.upcoming(30)).thenReturn(new UpcomingDeadlinesResponse(today, 30, today.plusDays(30),
                List.of(new DeadlineItem(DeadlineItem.Type.PROGRAMME, 1L, "Fund", today.plusDays(4), 4, 1L))));

        mockMvc.perform(get("/api/deadlines/upcoming"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days").value(30))
                .andExpect(jsonPath("$.items[0].type").value("PROGRAMME"))
                .andExpect(jsonPath("$.items[0].daysRemaining").value(4));
        verify(deadlineService).upcoming(30);
    }

    @Test
    void upcomingRejectsZeroDays() throws Exception {
        mockMvc.perform(get("/api/deadlines/upcoming").param("days", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("days"));
    }

    @Test
    void summaryReturnsCountsAndTotals() throws Exception {
        when(statsService.summary()).thenReturn(new SummaryResponse(
                Map.of(ApplicationStatus.DRAFT, 2L),
                List.of(new SummaryResponse.CurrencyTotals("EUR", new BigDecimal("3000.50"), new BigDecimal("2000.00")))));

        mockMvc.perform(get("/api/stats/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationsByStatus.DRAFT").value(2))
                .andExpect(jsonPath("$.amountsByCurrency[0].currency").value("EUR"))
                .andExpect(jsonPath("$.amountsByCurrency[0].totalApproved").value(2000.00));
    }
}
