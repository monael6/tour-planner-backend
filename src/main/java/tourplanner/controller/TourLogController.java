package tourplanner.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tourplanner.dto.TourLogDTO;
import tourplanner.service.TourLogService;

import java.security.Principal;
import java.util.List;

/**
 * Presentation Layer: TourLog Controller.
 * Handles HTTP requests for tour logs under a specific tour.
 * Scope: Protected.
 */
@RestController
@RequestMapping("/api/tours/{tourId}/logs")
@CrossOrigin(origins = "http://localhost:4200")
public class TourLogController {

    private final TourLogService tourLogService;

    public TourLogController(TourLogService tourLogService) {
        this.tourLogService = tourLogService;
    }

    /** GET /api/tours/{tourId}/logs */
    @GetMapping
    public List<TourLogDTO> getLogs(@PathVariable Long tourId, Principal principal) {
        return tourLogService.getLogsForTour(tourId, principal.getName());
    }

    /** POST /api/tours/{tourId}/logs */
    @PostMapping
    public TourLogDTO createLog(@PathVariable Long tourId,
                                @Valid @RequestBody TourLogDTO dto,
                                Principal principal) {
        return tourLogService.createLog(tourId, dto, principal.getName());
    }

    /** PUT /api/tours/{tourId}/logs/{logId} */
    @PutMapping("/{logId}")
    public TourLogDTO updateLog(@PathVariable Long tourId,
                                @PathVariable Long logId,
                                @Valid @RequestBody TourLogDTO dto,
                                Principal principal) {
        return tourLogService.updateLog(tourId, logId, dto, principal.getName());
    }

    /** DELETE /api/tours/{tourId}/logs/{logId} */
    @DeleteMapping("/{logId}")
    public ResponseEntity<?> deleteLog(@PathVariable Long tourId,
                                       @PathVariable Long logId,
                                       Principal principal) {
        tourLogService.deleteLog(tourId, logId, principal.getName());
        return ResponseEntity.ok().build();
    }
}
