package dev.yefymovych.granttracker.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** An organisation's application to one funding programme. */
@Entity
@Table(name = "grant_application")
public class GrantApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** LAZY so that loading an application does not always load its programme too. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "programme_id", nullable = false)
    private FundingProgramme programme;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal requestedAmount;

    @Column(nullable = false, length = 100)
    private String ownerName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    private LocalDate internalDeadline;

    private Instant submittedAt;

    @Column(length = 2000)
    private String notes;

    /** Required by JPA; application code uses the other constructor. */
    protected GrantApplication() {
    }

    /** A new application always starts as a draft. */
    public GrantApplication(FundingProgramme programme, String title, BigDecimal requestedAmount,
                            String ownerName, LocalDate internalDeadline, String notes) {
        this.programme = programme;
        this.title = title;
        this.requestedAmount = requestedAmount;
        this.ownerName = ownerName;
        this.internalDeadline = internalDeadline;
        this.notes = notes;
        this.status = ApplicationStatus.DRAFT;
    }

    public Long getId() { return id; }

    public FundingProgramme getProgramme() { return programme; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public void setRequestedAmount(BigDecimal requestedAmount) { this.requestedAmount = requestedAmount; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }

    public LocalDate getInternalDeadline() { return internalDeadline; }
    public void setInternalDeadline(LocalDate internalDeadline) { this.internalDeadline = internalDeadline; }

    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
