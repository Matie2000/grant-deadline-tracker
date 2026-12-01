package dev.yefymovych.granttracker.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A funding programme (grant call) that organisations can apply to. */
@Entity
@Table(name = "funding_programme")
public class FundingProgramme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 200)
    private String donor;

    @Column(length = 500)
    private String url;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal maxAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false)
    private LocalDate applicationDeadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ProgrammeStatus status;

    /** Required by JPA; application code uses the other constructor. */
    protected FundingProgramme() {
    }

    public FundingProgramme(String name, String donor, String url, BigDecimal maxAmount,
                            String currency, LocalDate applicationDeadline, ProgrammeStatus status) {
        this.name = name;
        this.donor = donor;
        this.url = url;
        this.maxAmount = maxAmount;
        this.currency = currency;
        this.applicationDeadline = applicationDeadline;
        this.status = status;
    }

    public Long getId() { return id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDonor() { return donor; }
    public void setDonor(String donor) { this.donor = donor; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public BigDecimal getMaxAmount() { return maxAmount; }
    public void setMaxAmount(BigDecimal maxAmount) { this.maxAmount = maxAmount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public LocalDate getApplicationDeadline() { return applicationDeadline; }
    public void setApplicationDeadline(LocalDate applicationDeadline) { this.applicationDeadline = applicationDeadline; }

    public ProgrammeStatus getStatus() { return status; }
    public void setStatus(ProgrammeStatus status) { this.status = status; }
}
