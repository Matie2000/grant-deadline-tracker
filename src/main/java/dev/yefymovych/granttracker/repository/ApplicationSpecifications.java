package dev.yefymovych.granttracker.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.domain.GrantApplication;

/**
 * Builds the WHERE clause for the optional filters of GET /api/applications.
 * A filter that is null is simply left out, which avoids "(:x is null or ...)" JPQL
 * that behaves differently on H2 and PostgreSQL.
 */
public final class ApplicationSpecifications {

    private ApplicationSpecifications() {
    }

    public static Specification<GrantApplication> withFilters(ApplicationStatus status, Long programmeId, String owner) {
        List<Specification<GrantApplication>> parts = new ArrayList<>();
        if (status != null) {
            parts.add((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (programmeId != null) {
            parts.add((root, query, cb) -> cb.equal(root.get("programme").get("id"), programmeId));
        }
        if (owner != null && !owner.isBlank()) {
            String wanted = owner.trim().toLowerCase();
            parts.add((root, query, cb) -> cb.equal(cb.lower(root.get("ownerName")), wanted));
        }
        return Specification.allOf(parts);
    }
}
