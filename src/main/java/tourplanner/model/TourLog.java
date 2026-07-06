package tourplanner.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * TourLog entity – records statistics of an accomplished tour.
 * Multiple logs can belong to one tour.
 */
@Entity
@Table(name = "tour_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime dateTime;

    @Column(columnDefinition = "TEXT")
    private String comment;

    /** e.g. "Easy", "Medium", "Hard" */
    @Column(nullable = false)
    private String difficulty;

    /** Actual distance covered in km */
    private double totalDistance;

    /** Actual time taken in minutes */
    private double totalTime;

    /** Rating 1–5 */
    @Column(nullable = false)
    private int rating;

    /** The tour this log belongs to */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tour_id", nullable = false)
    private Tour tour;
}
