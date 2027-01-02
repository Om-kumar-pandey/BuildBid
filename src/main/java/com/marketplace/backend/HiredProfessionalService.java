package com.marketplace.backend;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * BUILDBID — HIRED PROFESSIONAL SERVICE
 * 
 * Manages queries for hired professionals strictly scoped to the authenticated requester.
 * Unifies TWO distinct hiring sources at presentation layer using targeted JPQL projections
 * (avoiding unnecessary full-entity column selects, sensitive user columns, and N+1 lazy loads):
 * 1. Source A: Accepted Direct Hire (ClientServiceRequest where request.client.id == user.id and status == 'Accepted')
 *    Hired Via: DIRECT_HIRE
 * 2. Source B: Accepted Post Requirement (ProjectProfessionalApplication where project.customer.id == user.id and status == 'ACCEPTED')
 *    Hired Via: POST_REQUIREMENT
 */
@Service
public class HiredProfessionalService {

    private static final Logger log = LoggerFactory.getLogger(HiredProfessionalService.class);

    /**
     * Targeted read-only projection for accepted Direct Hire records.
     * Selects only the fields needed for HiredProfessionalDto (no password hashes or tokens).
     */
    public record DirectHireProjection(
            Long id,
            String requestId,
            Long professionalUserId,
            String professionalName,
            String professionalPhotoUrl,
            String professionalPhone,
            String professionalEmail,
            String professionalLocation,
            String requestLocation,
            String requestedService,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            Double clientBudget,
            String projectScope
    ) {}

    /**
     * Targeted read-only projection for accepted Post Requirement applications.
     * Selects only 6 columns from projects and 6 columns from users, insulating this endpoint
     * from unrelated project columns and sensitive user fields.
     */
    public record ApplicationProjection(
            Long id,
            String applicationId,
            Long projectDbId,
            String projectTitle,
            String title,
            String projectLocation,
            String projectCity,
            String projectDescription,
            Long professionalUserId,
            String professionalName,
            String professionalPhotoUrl,
            String professionalPhone,
            String professionalEmail,
            String professionalLocation,
            String tradeRole,
            LocalDateTime hiredAt,
            LocalDateTime createdAt,
            Double proposedRate,
            String rateType,
            Integer teamSize,
            String estimatedDuration,
            String coverMessage
    ) {}

    private final ClientServiceRequestRepository requestRepository;
    private final ProjectProfessionalApplicationRepository applicationRepository;

    @Autowired
    public HiredProfessionalService(
            ClientServiceRequestRepository requestRepository,
            ProjectProfessionalApplicationRepository applicationRepository
    ) {
        this.requestRepository = requestRepository;
        this.applicationRepository = applicationRepository;
    }

    public HiredProfessionalService(ClientServiceRequestRepository requestRepository) {
        this(requestRepository, null);
    }

    /**
     * Retrieves all accepted hired professionals (Direct Hire + Post Requirement)
     * strictly scoped to the authenticated requester.
     */
    @Transactional(readOnly = true)
    public List<HiredProfessionalDto> getHiredProfessionalsForUser(MarketplaceBackendApplication.MarketplaceUser clientUser) {
        if (clientUser == null || clientUser.getId() == null) {
            return Collections.emptyList();
        }

        List<HiredProfessionalDto> dtoList = new ArrayList<>();

        // 1. Source A: Direct Hire accepted requests (targeted projection, LEFT JOIN professional)
        List<DirectHireProjection> acceptedRequests;
        try {
            acceptedRequests = requestRepository.findAcceptedHiredDirectHireProjections(clientUser.getId(), "Accepted");
        } catch (Exception e) {
            log.error("HiredProfessionalService Source A (DIRECT_HIRE) query failed for userId={}: {} - {}",
                    clientUser.getId(), e.getClass().getName(), e.getMessage(), e);
            throw e;
        }

        if (acceptedRequests != null && !acceptedRequests.isEmpty()) {
            for (DirectHireProjection row : acceptedRequests) {
                if (row != null) {
                    dtoList.add(mapDirectHireToDto(row));
                }
            }
        }

        // 2. Source B: Post Requirement accepted applications (targeted projection, LEFT JOIN professional)
        if (applicationRepository != null) {
            List<ApplicationProjection> acceptedApps;
            try {
                acceptedApps = applicationRepository.findAcceptedHiredApplicationProjections(
                        clientUser.getId(),
                        ProjectProfessionalApplication.Status.ACCEPTED
                );
            } catch (Exception e) {
                log.error("HiredProfessionalService Source B (POST_REQUIREMENT) query failed for userId={}: {} - {}",
                        clientUser.getId(), e.getClass().getName(), e.getMessage(), e);
                throw e;
            }

            if (acceptedApps != null && !acceptedApps.isEmpty()) {
                for (ApplicationProjection row : acceptedApps) {
                    if (row != null) {
                        dtoList.add(mapApplicationToDto(row));
                    }
                }
            }
        }

        // Sort descending by hiring date (newest first)
        dtoList.sort((a, b) -> {
            if (a.getHiringDate() == null && b.getHiringDate() == null) return 0;
            if (a.getHiringDate() == null) return 1;
            if (b.getHiringDate() == null) return -1;
            return b.getHiringDate().compareTo(a.getHiringDate());
        });

        return dtoList;
    }

    /**
     * Maps an accepted Direct Hire projection row to HiredProfessionalDto.
     * Handles orphaned/missing professional references and nullable fields safely.
     */
    private HiredProfessionalDto mapDirectHireToDto(DirectHireProjection row) {
        HiredProfessionalDto dto = new HiredProfessionalDto();
        dto.setHiringId(row.requestId() != null ? row.requestId() : ("HIRE-" + row.id()));
        dto.setRequestId(row.requestId());

        if (row.professionalUserId() != null) {
            dto.setProfessionalUserId(row.professionalUserId());
            dto.setProfessionalName(row.professionalName());
            dto.setProfilePhotoUrl(row.professionalPhotoUrl());
            dto.setProfessionalRole("PROFESSIONAL");
            dto.setPhone(row.professionalPhone());
            dto.setEmail(row.professionalEmail());
            dto.setLocation(row.professionalLocation() != null && !row.professionalLocation().isBlank()
                    ? row.professionalLocation()
                    : (row.requestLocation() != null ? row.requestLocation() : ""));
        } else {
            dto.setLocation(row.requestLocation() != null ? row.requestLocation() : "");
        }

        dto.setServiceType(row.requestedService());
        dto.setService(row.requestedService());
        dto.setHiringDate(row.updatedAt() != null ? row.updatedAt() : row.createdAt());
        dto.setStatus("ACTIVE");
        dto.setHiredVia("DIRECT_HIRE");
        dto.setAgreedBudget(row.clientBudget());
        dto.setProjectScope(row.projectScope() != null ? row.projectScope() : "");

        return dto;
    }

    /**
     * Maps an accepted Post Requirement projection row to HiredProfessionalDto.
     * Populates authoritative hiredAt date, trade role, rate, and project context.
     * Handles orphaned/missing professional references and nullable fields safely.
     */
    private HiredProfessionalDto mapApplicationToDto(ApplicationProjection row) {
        HiredProfessionalDto dto = new HiredProfessionalDto();
        String fallbackAppId = row.applicationId() != null ? row.applicationId() : ("APP-" + row.id());
        dto.setHiringId(fallbackAppId);

        String projId = row.projectDbId() != null ? ("PRJ-" + row.projectDbId()) : null;
        dto.setRequestId(projId != null ? projId : fallbackAppId);

        if (row.professionalUserId() != null) {
            dto.setProfessionalUserId(row.professionalUserId());
            dto.setProfessionalName(row.professionalName());
            dto.setProfilePhotoUrl(row.professionalPhotoUrl());
            dto.setProfessionalRole("PROFESSIONAL");
            dto.setPhone(row.professionalPhone());
            dto.setEmail(row.professionalEmail());
            dto.setLocation(row.professionalLocation() != null && !row.professionalLocation().isBlank()
                    ? row.professionalLocation()
                    : (row.projectLocation() != null && !row.projectLocation().isBlank()
                            ? row.projectLocation()
                            : (row.projectCity() != null ? row.projectCity() : "")));
        } else {
            dto.setLocation(row.projectLocation() != null && !row.projectLocation().isBlank()
                    ? row.projectLocation()
                    : (row.projectCity() != null ? row.projectCity() : ""));
        }

        dto.setServiceType(row.tradeRole());
        dto.setService(row.tradeRole());
        dto.setHiringDate(row.hiredAt() != null ? row.hiredAt() : row.createdAt());
        dto.setStatus("ACTIVE");
        dto.setHiredVia("POST_REQUIREMENT");
        dto.setAgreedBudget(row.proposedRate());

        // Contextual project scope preview
        String resolvedTitle = row.projectTitle() != null && !row.projectTitle().isBlank()
                ? row.projectTitle()
                : row.title();
        StringBuilder scope = new StringBuilder();
        if (resolvedTitle != null && !resolvedTitle.isBlank()) {
            scope.append("Project: ").append(resolvedTitle);
        }
        if (row.coverMessage() != null && !row.coverMessage().isBlank()) {
            if (scope.length() > 0) {
                scope.append(" — ");
            }
            scope.append(row.coverMessage().trim());
        } else if (row.projectDescription() != null && !row.projectDescription().isBlank()) {
            if (scope.length() > 0) {
                scope.append(" — ");
            }
            scope.append(row.projectDescription().trim());
        }
        if (scope.length() == 0) {
            String tradeLabel = (row.tradeRole() != null && !row.tradeRole().isBlank())
                    ? row.tradeRole()
                    : "specialized trade";
            scope.append("Post requirement engagement for ").append(tradeLabel).append(".");
        }
        dto.setProjectScope(scope.toString());

        // Context enrichment fields
        dto.setProjectId(projId);
        dto.setProjectTitle(resolvedTitle);
        dto.setTradeRole(row.tradeRole());
        dto.setRateType(row.rateType());
        dto.setTeamSize(row.teamSize());
        dto.setEstimatedDuration(row.estimatedDuration());

        return dto;
    }
}
