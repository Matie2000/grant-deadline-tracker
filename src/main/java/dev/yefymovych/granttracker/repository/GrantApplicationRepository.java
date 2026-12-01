package dev.yefymovych.granttracker.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.domain.GrantApplication;

public interface GrantApplicationRepository
        extends JpaRepository<GrantApplication, Long>, JpaSpecificationExecutor<GrantApplication> {

    boolean existsByProgrammeId(Long programmeId);

    /**
     * Same as the inherited findAll(spec, pageable) but loads the programme in the same
     * SQL statement, so a page of 20 applications does not trigger 20 extra queries.
     */
    @Override
    @EntityGraph(attributePaths = "programme")
    Page<GrantApplication> findAll(Specification<GrantApplication> spec, Pageable pageable);

    @Query("""
            select a from GrantApplication a join fetch a.programme
            where a.status in :statuses
              and a.internalDeadline between :from and :to
            order by a.internalDeadline, a.id
            """)
    List<GrantApplication> findWithInternalDeadlineBetween(@Param("statuses") Collection<ApplicationStatus> statuses,
                                                           @Param("from") LocalDate from,
                                                           @Param("to") LocalDate to);

    @Query("""
            select a.status as status, count(a) as total
            from GrantApplication a
            group by a.status
            """)
    List<StatusCount> countByStatus();

    /**
     * One row per currency. Withdrawn applications are not counted as requested money;
     * the approved column only counts APPROVED applications.
     */
    @Query("""
            select p.currency as currency,
                   coalesce(sum(case when a.status <> WITHDRAWN then a.requestedAmount else 0 end), 0) as totalRequested,
                   coalesce(sum(case when a.status = APPROVED then a.requestedAmount else 0 end), 0) as totalApproved
            from GrantApplication a join a.programme p
            group by p.currency
            order by p.currency
            """)
    List<CurrencyTotals> sumAmountsByCurrency();

    /** Read-only views for the aggregate queries above (Spring Data maps the aliases to getters). */
    interface StatusCount {
        ApplicationStatus getStatus();

        long getTotal();
    }

    interface CurrencyTotals {
        String getCurrency();

        BigDecimal getTotalRequested();

        BigDecimal getTotalApproved();
    }
}
