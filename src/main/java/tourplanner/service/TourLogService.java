package tourplanner.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tourplanner.dto.TourLogDTO;
import tourplanner.model.Tour;
import tourplanner.model.TourLog;
import tourplanner.model.User;
import tourplanner.repository.TourLogRepository;
import tourplanner.repository.TourRepository;
import tourplanner.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Business Layer: TourLog Service.
 * Handles CRUD for tour logs, with ownership checks.
 */
@Service
@Transactional
public class TourLogService {

    private static final Logger logger = LogManager.getLogger(TourLogService.class);

    private final TourLogRepository tourLogRepository;
    private final TourRepository tourRepository;
    private final UserRepository userRepository;

    public TourLogService(TourLogRepository tourLogRepository,
                          TourRepository tourRepository,
                          UserRepository userRepository) {
        this.tourLogRepository = tourLogRepository;
        this.tourRepository = tourRepository;
        this.userRepository = userRepository;
    }

    /** Get all logs for a tour (verifying ownership) */
    @Transactional(readOnly = true)
    public List<TourLogDTO> getLogsForTour(Long tourId, String username) {
        logger.info("Fetching logs for tour {} (user: {})", tourId, username);
        verifyTourOwnership(tourId, username);
        return tourLogRepository.findByTourId(tourId)
                .stream()
                .map(TourLogDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /** Create a new log for a tour */
    public TourLogDTO createLog(Long tourId, TourLogDTO dto, String username) {
        logger.info("Creating log for tour {} (user: {})", tourId, username);
        Tour tour = verifyTourOwnership(tourId, username);

        TourLog log = TourLog.builder()
                .tour(tour)
                .dateTime(dto.getDateTime())
                .comment(dto.getComment())
                .difficulty(dto.getDifficulty())
                .totalDistance(dto.getTotalDistance())
                .totalTime(dto.getTotalTime())
                .rating(dto.getRating())
                .build();

        TourLog saved = tourLogRepository.save(log);
        logger.info("TourLog created with id: {}", saved.getId());
        return TourLogDTO.fromEntity(saved);
    }

    /** Update an existing log */
    public TourLogDTO updateLog(Long tourId, Long logId, TourLogDTO dto, String username) {
        logger.info("Updating log {} for tour {} (user: {})", logId, tourId, username);
        verifyTourOwnership(tourId, username);

        TourLog log = tourLogRepository.findByIdAndTourId(logId, tourId)
                .orElseThrow(() -> new IllegalArgumentException("Tour log not found"));

        log.setDateTime(dto.getDateTime());
        log.setComment(dto.getComment());
        log.setDifficulty(dto.getDifficulty());
        log.setTotalDistance(dto.getTotalDistance());
        log.setTotalTime(dto.getTotalTime());
        log.setRating(dto.getRating());

        TourLog updated = tourLogRepository.save(log);
        logger.info("TourLog {} updated successfully", logId);
        return TourLogDTO.fromEntity(updated);
    }

    /** Delete a log */
    public void deleteLog(Long tourId, Long logId, String username) {
        logger.info("Deleting log {} from tour {} (user: {})", logId, tourId, username);
        verifyTourOwnership(tourId, username);

        TourLog log = tourLogRepository.findByIdAndTourId(logId, tourId)
                .orElseThrow(() -> new IllegalArgumentException("Tour log not found"));

        tourLogRepository.delete(log);
        logger.info("TourLog {} deleted", logId);
    }

    /** Verify that the tour belongs to the current user – security check */
    private Tour verifyTourOwnership(Long tourId, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return tourRepository.findByIdAndUserId(tourId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Tour not found or access denied"));
    }
}
