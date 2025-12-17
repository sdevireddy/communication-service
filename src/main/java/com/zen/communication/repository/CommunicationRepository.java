package com.zen.communication.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.zen.entities.tenant.Communication;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CommunicationRepository extends JpaRepository<Communication, Long> {
    
    /**
     * Find communications by entity type, entity ID, and communication type
     */
    List<Communication> findByEntityTypeAndEntityIdAndCommunicationTypeOrderByCreatedAtDesc(
        Communication.EntityType entityType, 
        Long entityId, 
        Communication.CommunicationType communicationType
    );
    
    /**
     * Find communication by external ID (WhatsApp message ID)
     */
    Optional<Communication> findByExternalId(String externalId);
    
    /**
     * Find communications by communication type and date range
     */
    List<Communication> findByCommunicationTypeAndCreatedAtBetween(
        Communication.CommunicationType communicationType,
        LocalDateTime startDate,
        LocalDateTime endDate
    );
    
    /**
     * Find communications by entity type and ID
     */
    List<Communication> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
        Communication.EntityType entityType, 
        Long entityId
    );
    
    /**
     * Find communications by status and communication type
     */
    List<Communication> findByStatusAndCommunicationType(
        Communication.CommunicationStatus status,
        Communication.CommunicationType communicationType
    );
    
    /**
     * Find communications by direction and communication type
     */
    List<Communication> findByDirectionAndCommunicationType(
        Communication.Direction direction,
        Communication.CommunicationType communicationType
    );
    
    /**
     * Find recent communications for a specific entity
     */
    @Query("SELECT c FROM Communication c WHERE c.entityType = :entityType AND c.entityId = :entityId " +
           "AND c.communicationType = :communicationType AND c.createdAt >= :since ORDER BY c.createdAt DESC")
    List<Communication> findRecentCommunications(
        @Param("entityType") Communication.EntityType entityType,
        @Param("entityId") Long entityId,
        @Param("communicationType") Communication.CommunicationType communicationType,
        @Param("since") LocalDateTime since
    );
    
    /**
     * Count communications by status for a date range
     */
    @Query("SELECT c.status, COUNT(c) FROM Communication c WHERE c.communicationType = :communicationType " +
           "AND c.createdAt BETWEEN :startDate AND :endDate GROUP BY c.status")
    List<Object[]> countByStatusAndDateRange(
        @Param("communicationType") Communication.CommunicationType communicationType,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );
    
    /**
     * Find failed communications for retry
     */
    @Query("SELECT c FROM Communication c WHERE c.status = 'FAILED' AND c.communicationType = :communicationType " +
           "AND c.createdAt >= :since ORDER BY c.createdAt DESC")
    List<Communication> findFailedCommunicationsForRetry(
        @Param("communicationType") Communication.CommunicationType communicationType,
        @Param("since") LocalDateTime since
    );
    
    /**
     * Find communications scheduled for retry
     */
    List<Communication> findByStatusAndNextRetryAtBefore(
        Communication.CommunicationStatus status,
        LocalDateTime nextRetryAt
    );
    
    /**
     * Find communications by status
     */
    List<Communication> findByStatus(Communication.CommunicationStatus status);
    
    /**
     * Count communications by retry count
     */
    @Query("SELECT c.retryCount, COUNT(c) FROM Communication c WHERE c.retryCount > 0 GROUP BY c.retryCount")
    List<Object[]> countByRetryCount();
}
