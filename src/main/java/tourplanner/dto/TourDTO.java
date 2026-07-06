package tourplanner.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import tourplanner.model.Tour;

/**
 * DTO for Tour – separates API response from internal JPA entity.
 * Includes computed fields (popularity, childFriendliness) as plain strings.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourDTO {

    private Long id;

    @NotBlank(message = "Name is required")
    private String name;

    private String description;

    @NotBlank(message = "From location is required")
    private String fromLocation;

    @NotBlank(message = "To location is required")
    private String toLocation;

    @NotBlank(message = "Transport type is required")
    private String transportType;

    private double distance;
    private double estimatedTime;
    private String routeInformation;
    private String imageUrl;

    // Computed attributes
    private String popularity;
    private String childFriendliness;

    /** Convert Tour entity to DTO */
    public static TourDTO fromEntity(Tour tour) {
        return TourDTO.builder()
                .id(tour.getId())
                .name(tour.getName())
                .description(tour.getDescription())
                .fromLocation(tour.getFromLocation())
                .toLocation(tour.getToLocation())
                .transportType(tour.getTransportType())
                .distance(tour.getDistance())
                .estimatedTime(tour.getEstimatedTime())
                .routeInformation(tour.getRouteInformation())
                .imageUrl(tour.getImageUrl())
                .popularity(tour.getPopularity())
                .childFriendliness(tour.getChildFriendliness())
                .build();
    }
}
