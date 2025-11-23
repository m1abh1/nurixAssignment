package com.example.demo.repo;

import com.example.demo.model.entity.JobEntity;
import com.example.demo.model.enums.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<JobEntity, UUID> {

    /**
     * Poll jobs READY for processing with SKIP LOCKED.
     * MySQL 8.0+ only.
     */
    @Query(
            value = """
                SELECT *
                FROM job_requests
                WHERE status IN ('PENDING','RETRY', 'RUNNING')
                  AND next_polling_at <= NOW()
                  AND (lease_owner IS NULL OR lease_until < NOW())
                  AND retries < max_retries
                ORDER BY created_at
                LIMIT :limit
                FOR UPDATE SKIP LOCKED
                """,
            nativeQuery = true
    )
    List<JobEntity> pollAndLock(@Param("limit") int limit);


    /**
     * Acquire lease for the selected jobs.
     */
    @Modifying
    @Query(
            value = """
                UPDATE job_requests
                SET lease_owner = :owner,
                    lease_until = DATE_ADD(NOW(), INTERVAL :leaseSeconds SECOND),
                    status = 'RUNNING',
                    updated_at = NOW()
                WHERE id IN (:ids)
                """,
            nativeQuery = true
    )
    int leaseJobs(
            @Param("owner") String owner,
            @Param("leaseSeconds") int leaseSeconds,
            @Param("ids") List<UUID> ids
    );


    @Query(value = """
        SELECT * FROM job_requests
        WHERE (status = 'ERROR' OR retries >= max_retries)
          AND (lease_owner IS NULL OR lease_until < NOW())
        """, nativeQuery = true)
    List<JobEntity> findDlqEligibleJobs();

    long countByTenantIdAndStatusIn(String tenantId, List<String> statuses);

    JobEntity findByTenantIdAndIdempotencyKey(String tenantId, String idempotencyKey);

    List<JobEntity> findByStatusAndTenantId(Status status, String tenantId);

    List<JobEntity> findByStatus(Status status);

    List<JobEntity> findByTenantId(String tenantId);

    boolean existsByTenantIdAndIdempotencyKey(String tenantId, String idempotencyKey);


}
