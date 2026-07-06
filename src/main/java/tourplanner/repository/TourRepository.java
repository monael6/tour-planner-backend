package tourplanner.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tourplanner.model.Tour;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Layer: Tour Repository.
 * Provides CRUD + Full-Text-Search queries via JPA.
 */
@Repository
public interface TourRepository extends JpaRepository<Tour, Long> {

    /** Get all tours for a specific user */
    List<Tour> findByUserId(Long userId);

    /** Find a specific tour by ID, only if it belongs to the given user */
    Optional<Tour> findByIdAndUserId(Long id, Long userId);

    /**
     * Full-text search across name, description, fromLocation, toLocation, transportType.
     * Also searches computed fields via subquery on logs.
     */
    @Query("SELECT DISTINCT t FROM Tour t " +
           "LEFT JOIN t.tourLogs l " +
           "WHERE t.user.id = :userId AND (" +
           "  LOWER(t.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "  LOWER(t.description) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "  LOWER(t.fromLocation) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "  LOWER(t.toLocation) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "  LOWER(t.transportType) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "  LOWER(CAST(l.difficulty AS string)) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "  LOWER(l.comment) LIKE LOWER(CONCAT('%', :query, '%'))" +
           ")")
    List<Tour> searchByUserIdAndQuery(@Param("userId") Long userId, @Param("query") String query);
}
