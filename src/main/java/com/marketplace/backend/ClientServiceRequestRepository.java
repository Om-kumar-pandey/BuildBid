package com.marketplace.backend;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClientServiceRequestRepository extends JpaRepository<ClientServiceRequest, Long> {

    List<ClientServiceRequest> findByProfessional_IdOrderByCreatedAtDesc(Long professionalId);

    List<ClientServiceRequest> findByProfessional_IdAndStatusIgnoreCaseOrderByCreatedAtDesc(Long professionalId, String status);

    List<ClientServiceRequest> findByClient_IdOrderByCreatedAtDesc(Long clientId);

    List<ClientServiceRequest> findByClient_IdAndStatusIgnoreCaseOrderByCreatedAtDesc(Long clientId, String status);

    @Query("""
            SELECT new com.marketplace.backend.HiredProfessionalService$DirectHireProjection(
                csr.id,
                csr.requestId,
                pr.id,
                pr.name,
                pr.profilePhotoUrl,
                pr.phone,
                pr.email,
                pr.location,
                csr.location,
                csr.requestedService,
                csr.createdAt,
                csr.updatedAt,
                csr.clientBudget,
                csr.projectScope
            )
            FROM ClientServiceRequest csr
            LEFT JOIN csr.professional pr
            WHERE csr.client.id = :clientId
              AND UPPER(csr.status) = UPPER(:status)
            ORDER BY COALESCE(csr.updatedAt, csr.createdAt) DESC, csr.id DESC
            """)
    List<HiredProfessionalService.DirectHireProjection> findAcceptedHiredDirectHireProjections(
            @Param("clientId") Long clientId,
            @Param("status") String status
    );

    Optional<ClientServiceRequest> findByRequestId(String requestId);

    Optional<ClientServiceRequest> findByIdAndProfessional_Id(Long id, Long professionalId);

    Optional<ClientServiceRequest> findByRequestIdAndProfessional_Id(String requestId, Long professionalId);

    long countByProfessional_Id(Long professionalId);

    long countByProfessional_IdAndStatusIgnoreCase(Long professionalId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT csr FROM ClientServiceRequest csr WHERE csr.id = :id")
    Optional<ClientServiceRequest> findByIdForUpdate(@Param("id") Long id);
}
