package tourplanner.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tourplanner.model.TourLog;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Layer: TourLog Repository.
 */
@Repository
public interface TourLogRepository extends JpaRepository<TourLog, Long> {

    /** All logs for a given tour */
    List<TourLog> findByTourId(Long tourId);

    /** Find a specific log, ensuring it belongs to the correct tour (security) */
    Optional<TourLog> findByIdAndTourId(Long id, Long tourId);

    /** Count logs for a tour (used for popularity calculation) */
    long countByTourId(Long tourId);
}
