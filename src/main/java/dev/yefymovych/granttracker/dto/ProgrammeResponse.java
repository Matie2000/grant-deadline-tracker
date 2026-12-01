package dev.yefymovych.granttracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;

public record ProgrammeResponse(
        Long id,
        String name,
        String donor,
        String url,
        BigDecimal maxAmount,
        String currency,
        LocalDate applicationDeadline,
        ProgrammeStatus status) {

    public static ProgrammeResponse from(FundingProgramme p) {
        return new ProgrammeResponse(p.getId(), p.getName(), p.getDonor(), p.getUrl(), p.getMaxAmount(),
                p.getCurrency(), p.getApplicationDeadline(), p.getStatus());
    }
}
