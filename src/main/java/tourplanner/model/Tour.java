package tourplanner.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.util.ArrayList;
import java.util.List;

/**
 * Tour entity – core domain object.
 * Stored in PostgreSQL via JPA/Hibernate (ORM Mapper).
 * Each tour belongs to exactly one User.
 */
@Entity
@Table(name = "tours")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tour {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private String fromLocation;

    @Column(nullable = false)
    private String toLocation;

    /** e.g. "Walking", "Bike", "Running", "Car" */
    @Column(nullable = false)
    private String transportType;

    /** Distance in kilometers (retrieved from OpenRouteService) */
    private double distance;

    /** Estimated time in minutes (retrieved from OpenRouteService) */
    private double estimatedTime;

    /** GeoJSON or encoded polyline for the route map */
    @Column(columnDefinition = "TEXT")
    private String routeInformation;

    /** Path to image file stored on filesystem */
    private String imageUrl;

    /** Owner of this tour – no sharing between users */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** All logs for this tour */
    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TourLog> tourLogs = new ArrayList<>();

    /**
     * Computed attribute: Popularity is derived from number of logs.
     * Design Pattern: computed value in domain model.
     * @Transient sagt JPA/Hibernate, dass dieses Feld NICHT in der DB gespeichert,
     * sondern bei jeder API-Anfrage dynamisch berechnet wird.
     */
    @Transient
    public String getPopularity() {
        // Zählt die Logbucheinträge (wie oft wurde die Tour gefahren?)
        int count = tourLogs == null ? 0 : tourLogs.size();
        if (count == 0) return "None";
        if (count <= 2) return "Low";      // 1-2 Fahrten
        if (count <= 5) return "Medium";   // 3-5 Fahrten
        return "High";                     // > 5 Fahrten
    }

    /**
     * Computed attribute: Child-friendliness derived from recorded difficulty,
     * total times and distances across all logs.
     * @Transient sagt JPA/Hibernate, dass dieses Feld NICHT in der DB gespeichert,
     * sondern live berechnet wird.
     */
    @Transient
    public String getChildFriendliness() {
        if (tourLogs == null || tourLogs.isEmpty()) return "Unknown";

        // Prüft, ob irgendein Logeintrag als "Hard" eingestuft wurde
        boolean hasHard = tourLogs.stream()
                .anyMatch(l -> "Hard".equalsIgnoreCase(l.getDifficulty()));
        
        // Berechnet die durchschnittliche Distanz und Fahrtdauer aller Logs
        double avgDist = tourLogs.stream()
                .mapToDouble(TourLog::getTotalDistance)
                .average().orElse(0);
        double avgTime = tourLogs.stream()
                .mapToDouble(TourLog::getTotalTime)
                .average().orElse(0);

        // Kriterien für Kinderfreundlichkeit:
        // - Wenn schwer, > 10 km oder > 2 Std. ➔ "Low"
        // - Wenn > 5 km oder > 1 Std. ➔ "Medium"
        // - Ansonsten flach und kurz ➔ "High"
        if (hasHard || avgDist > 10 || avgTime > 120) return "Low";
        if (avgDist > 5 || avgTime > 60) return "Medium";
        return "High";
    }
}