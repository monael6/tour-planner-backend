package tourplanner.controller;

import jakarta.validation.Valid;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tourplanner.dto.TourDTO;
import tourplanner.service.TourService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.util.List;
import java.util.UUID;

/**
 * Presentation Layer: Tour Controller.
 * Handles HTTP requests for tours.
 * Scope: Protected, only accessible to authenticated users.
 */
@RestController
@RequestMapping("/api/tours")
@CrossOrigin(origins = "http://localhost:4200")
public class TourController {

    private static final Logger logger = LogManager.getLogger(TourController.class);
    private final TourService tourService;

    public TourController(TourService tourService) {
        this.tourService = tourService;
    }

    /** GET /api/tours */
    @GetMapping
    public List<TourDTO> getTours(Principal principal) {
        return tourService.getToursByUser(principal.getName());
    }

    /** GET /api/tours/{id} */
    @GetMapping("/{id}")
    public TourDTO getTourById(@PathVariable Long id, Principal principal) {
        return tourService.getTourById(id, principal.getName());
    }

    /** POST /api/tours */
    @PostMapping
    public TourDTO createTour(@Valid @RequestBody TourDTO dto, Principal principal) {
        return tourService.createTour(dto, principal.getName());
    }

    /** PUT /api/tours/{id} */
    @PutMapping("/{id}")
    public TourDTO updateTour(@PathVariable Long id, @Valid @RequestBody TourDTO dto, Principal principal) {
        return tourService.updateTour(id, dto, principal.getName());
    }

    /** DELETE /api/tours/{id} */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteTour(@PathVariable Long id, Principal principal) {
        tourService.deleteTour(id, principal.getName());
        return ResponseEntity.ok().build();
    }

    /** GET /api/tours/search?query=xxx */
    @GetMapping("/search")
    public List<TourDTO> searchTours(@RequestParam("query") String query, Principal principal) {
        return tourService.searchTours(query, principal.getName());
    }

    /** GET /api/tours/export */
    @GetMapping("/export")
    public ResponseEntity<String> exportTours(Principal principal) {
        String json = tourService.exportToursAsJson(principal.getName());
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=tours_export.json")
                .header("Content-Type", "application/json")
                .body(json);
    }

    /** GET /api/tours/{id}/pdf */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> getTourPdf(@PathVariable Long id, Principal principal) {
        logger.info("REST request to generate PDF for tour {}", id);
        byte[] pdf = tourService.generateTourReport(id, principal.getName());
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=tour_" + id + "_report.pdf")
                .header("Content-Type", "application/pdf")
                .body(pdf);
    }

    /** GET /api/tours/pdf-summary */
    @GetMapping("/pdf-summary")
    public ResponseEntity<byte[]> getSummaryPdf(Principal principal) {
        logger.info("REST request to generate PDF summary for user {}", principal.getName());
        byte[] pdf = tourService.generateSummaryReport(principal.getName());
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=tours_summary.pdf")
                .header("Content-Type", "application/pdf")
                .body(pdf);
    }

    /** POST /api/tours/import */
    @PostMapping("/import")
    public List<TourDTO> importTours(@RequestBody String json, Principal principal) {
        return tourService.importToursFromJson(json, principal.getName());
    }

    /**
     * POST /api/tours/{id}/image
     * Upload an image file for the tour map / route information.
     * Saved to local filesystem.
     */
    @PostMapping("/{id}/image")
    public ResponseEntity<?> uploadImage(@PathVariable Long id,
                                         @RequestParam("file") MultipartFile file,
                                         Principal principal) {
        try {
            TourDTO tour = tourService.getTourById(id, principal.getName());
            
            // Create directory if not exists
            Path uploadPath = Paths.get("./tour-images");
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            String extension = "";
            String fileName = file.getOriginalFilename();
            if (fileName != null && fileName.contains(".")) {
                extension = fileName.substring(fileName.lastIndexOf("."));
            }
            
            String newFileName = UUID.randomUUID().toString() + extension;
            Path filePath = uploadPath.resolve(newFileName);
            Files.copy(file.getInputStream(), filePath);

            tour.setImageUrl("/api/tours/image/" + newFileName);
            tourService.updateTour(id, tour, principal.getName());

            logger.info("Uploaded image {} for tour {}", newFileName, id);
            return ResponseEntity.ok(java.util.Map.of("imageUrl", tour.getImageUrl()));
        } catch (IOException e) {
            logger.error("Failed to store image: {}", e.getMessage());
            return ResponseEntity.status(500).body(java.util.Map.of("message", "Failed to upload image"));
        }
    }

    /**
     * GET /api/tours/image/{fileName}
     * Serve uploaded images from local filesystem.
     */
    @GetMapping("/image/{fileName}")
    @ResponseBody
    public ResponseEntity<byte[]> getImage(@PathVariable String fileName) {
        try {
            Path filePath = Paths.get("./tour-images").resolve(fileName);
            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }
            byte[] image = Files.readAllBytes(filePath);
            String contentType = Files.probeContentType(filePath);
            return ResponseEntity.ok()
                    .header("Content-Type", contentType != null ? contentType : "image/jpeg")
                    .body(image);
        } catch (IOException e) {
            return ResponseEntity.status(500).build();
        }
    }
}