package tourplanner.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import tourplanner.model.TourLog;

import java.time.LocalDateTime;

/**
 * DTO for TourLog – used for both incoming requests and outgoing responses.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourLogDTO {

    private Long id;
    private Long tourId;

    @NotNull(message = "Date/time is required")
    private LocalDateTime dateTime;

    private String comment;

    @NotBlank(message = "Difficulty is required")
    private String difficulty;

    private double totalDistance;
    private double totalTime;

    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must be at most 5")
    private int rating;

    /** Convert TourLog entity to DTO */
    public static TourLogDTO fromEntity(TourLog log) {
        return TourLogDTO.builder()
                .id(log.getId())
                .tourId(log.getTour().getId())
                .dateTime(log.getDateTime())
                .comment(log.getComment())
                .difficulty(log.getDifficulty())
                .totalDistance(log.getTotalDistance())
                .totalTime(log.getTotalTime())
                .rating(log.getRating())
                .build();
    }
}
