package tourplanner.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tourplanner.dto.TourDTO;
import tourplanner.model.Tour;
import tourplanner.model.User;
import tourplanner.repository.TourRepository;
import tourplanner.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Business Layer: Tour Service.
 * Handles all tour CRUD operations, search, import/export.
 * Only allows access to tours owned by the authenticated user.
 */
@Service
@Transactional
public class TourService {

    private static final Logger logger = LogManager.getLogger(TourService.class);

    private final TourRepository tourRepository;
    private final UserRepository userRepository;
    private final OpenRouteApiService openRouteApiService;
    private final PdfReportService pdfReportService;
    private final ObjectMapper objectMapper;

    public TourService(TourRepository tourRepository,
                       UserRepository userRepository,
                       OpenRouteApiService openRouteApiService,
                       PdfReportService pdfReportService) {
        this.tourRepository = tourRepository;
        this.userRepository = userRepository;
        this.openRouteApiService = openRouteApiService;
        this.pdfReportService = pdfReportService;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /** Get all tours for the authenticated user */
    @Transactional(readOnly = true)
    public List<TourDTO> getToursByUser(String username) {
        logger.info("Fetching tours for user: {}", username);
        User user = getUser(username);
        List<Tour> tours = tourRepository.findByUserId(user.getId());
        tours.forEach(t -> t.getTourLogs().size());
        return tours.stream().map(TourDTO::fromEntity).collect(Collectors.toList());
    }

    /** Get a single tour by ID (only if owned by user) */
    @Transactional(readOnly = true)
    public TourDTO getTourById(Long id, String username) {
        User user = getUser(username);
        Tour tour = tourRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> {
                    logger.warn("Tour {} not found for user {}", id, username);
                    return new IllegalArgumentException("Tour not found");
                });
        tour.getTourLogs().size();
        return TourDTO.fromEntity(tour);
    }

    /** Create a new tour */
    public TourDTO createTour(TourDTO dto, String username) {
        logger.info("Creating tour '{}' for user: {}", dto.getName(), username);
        User user = getUser(username);

        double distance = dto.getDistance();
        double estimatedTime = dto.getEstimatedTime();
        String routeInformation = dto.getRouteInformation();

        // Fetch route details automatically from OpenRouteService if locations are specified
        if (dto.getFromLocation() != null && !dto.getFromLocation().isBlank() &&
            dto.getToLocation() != null && !dto.getToLocation().isBlank()) {
            try {
                OpenRouteApiService.RouteInfo routeInfo = openRouteApiService.getRoute(
                        dto.getFromLocation(), dto.getToLocation(), dto.getTransportType());
                distance = routeInfo.distanceKm();
                estimatedTime = routeInfo.durationMin();
                routeInformation = routeInfo.geoJson();
            } catch (Exception e) {
                logger.warn("Failed to fetch route details from ORS, using default values: {}", e.getMessage());
            }
        }

        Tour tour = Tour.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .fromLocation(dto.getFromLocation())
                .toLocation(dto.getToLocation())
                .transportType(dto.getTransportType())
                .distance(distance)
                .estimatedTime(estimatedTime)
                .routeInformation(routeInformation)
                .imageUrl(dto.getImageUrl())
                .user(user)
                .build();

        Tour saved = tourRepository.save(tour);
        logger.info("Tour created with id: {}", saved.getId());
        return TourDTO.fromEntity(saved);
    }

    /** Update an existing tour */
    public TourDTO updateTour(Long id, TourDTO dto, String username) {
        logger.info("Updating tour {} for user: {}", id, username);
        User user = getUser(username);

        Tour tour = tourRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Tour not found"));

        tour.setName(dto.getName());
        tour.setDescription(dto.getDescription());
        
        // Re-fetch route details if locations or transport type changed
        if (!tour.getFromLocation().equalsIgnoreCase(dto.getFromLocation()) ||
            !tour.getToLocation().equalsIgnoreCase(dto.getToLocation()) ||
            !tour.getTransportType().equalsIgnoreCase(dto.getTransportType())) {
            try {
                OpenRouteApiService.RouteInfo routeInfo = openRouteApiService.getRoute(
                        dto.getFromLocation(), dto.getToLocation(), dto.getTransportType());
                tour.setDistance(routeInfo.distanceKm());
                tour.setEstimatedTime(routeInfo.durationMin());
                tour.setRouteInformation(routeInfo.geoJson());
            } catch (Exception e) {
                logger.warn("Failed to update route details from ORS, using default values: {}", e.getMessage());
                tour.setDistance(dto.getDistance());
                tour.setEstimatedTime(dto.getEstimatedTime());
                tour.setRouteInformation(dto.getRouteInformation());
            }
        } else {
            tour.setDistance(dto.getDistance());
            tour.setEstimatedTime(dto.getEstimatedTime());
            tour.setRouteInformation(dto.getRouteInformation());
        }

        tour.setFromLocation(dto.getFromLocation());
        tour.setToLocation(dto.getToLocation());
        tour.setTransportType(dto.getTransportType());
        
        if (dto.getImageUrl() != null) {
            tour.setImageUrl(dto.getImageUrl());
        }

        Tour updated = tourRepository.save(tour);
        updated.getTourLogs().size();
        logger.info("Tour {} updated successfully", id);
        return TourDTO.fromEntity(updated);
    }

    /** Delete a tour (only if owned by user) */
    public void deleteTour(Long id, String username) {
        logger.info("Deleting tour {} for user: {}", id, username);
        User user = getUser(username);
        Tour tour = tourRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Tour not found"));
        tourRepository.delete(tour);
        logger.info("Tour {} deleted", id);
    }

    /** Full-text search */
    @Transactional(readOnly = true)
    public List<TourDTO> searchTours(String query, String username) {
        logger.info("Searching tours for user '{}' with query: '{}'", username, query);
        User user = getUser(username);
        List<Tour> results = tourRepository.searchByUserIdAndQuery(user.getId(), query);
        results.forEach(t -> t.getTourLogs().size());
        return results.stream().map(TourDTO::fromEntity).collect(Collectors.toList());
    }

    /** Export all tours as JSON string */
    @Transactional(readOnly = true)
    public String exportToursAsJson(String username) {
        try {
            List<TourDTO> tours = getToursByUser(username);
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(tours);
        } catch (Exception e) {
            logger.error("Export failed: {}", e.getMessage());
            throw new RuntimeException("Export failed: " + e.getMessage());
        }
    }

    /** Import tours from JSON string */
    public List<TourDTO> importToursFromJson(String json, String username) {
        try {
            List<TourDTO> dtos = objectMapper.readValue(json, new TypeReference<>() {});
            return dtos.stream()
                    .map(dto -> {
                        dto.setId(null); // force new entries
                        return createTour(dto, username);
                    })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            logger.error("Import failed: {}", e.getMessage());
            throw new RuntimeException("Import failed: " + e.getMessage());
        }
    }

    private User getUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));
    }

    @Transactional(readOnly = true)
    public byte[] generateTourReport(Long id, String username) {
        User user = getUser(username);
        Tour tour = tourRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Tour not found"));
        // Force load logs
        tour.getTourLogs().size();
        return pdfReportService.generateTourReport(tour);
    }

    @Transactional(readOnly = true)
    public byte[] generateSummaryReport(String username) {
        User user = getUser(username);
        List<Tour> tours = tourRepository.findByUserId(user.getId());
        tours.forEach(t -> t.getTourLogs().size());
        return pdfReportService.generateSummaryReport(tours);
    }
}
