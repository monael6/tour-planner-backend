package tourplanner.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tourplanner.dto.TourDTO;
import tourplanner.model.Tour;
import tourplanner.model.User;
import tourplanner.repository.TourRepository;
import tourplanner.repository.UserRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TourServiceTest {

    @Mock
    private TourRepository tourRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OpenRouteApiService openRouteApiService;

    @InjectMocks
    private TourService tourService;

    private User testUser;
    private Tour testTour;
    private TourDTO tourDto;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("owner")
                .email("owner@mail.com")
                .password("hashed")
                .tours(new ArrayList<>())
                .build();

        testTour = Tour.builder()
                .id(100L)
                .name("Vienna Walk")
                .description("City tour")
                .fromLocation("Stephansplatz")
                .toLocation("Prater")
                .transportType("Walking")
                .distance(4.5)
                .estimatedTime(60.0)
                .user(testUser)
                .tourLogs(new ArrayList<>())
                .build();

        tourDto = TourDTO.builder()
                .name("Vienna Walk")
                .description("City tour")
                .fromLocation("Stephansplatz")
                .toLocation("Prater")
                .transportType("Walking")
                .distance(4.5)
                .estimatedTime(60.0)
                .build();

        try {
            lenient().when(openRouteApiService.getRoute(any(), any(), any()))
                    .thenReturn(new OpenRouteApiService.RouteInfo(4.5, 60.0, "{}"));
        } catch (Exception e) {
            // ignore
        }
    }

    @Test
    void getToursByUser_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByUserId(testUser.getId())).thenReturn(List.of(testTour));

        List<TourDTO> tours = tourService.getToursByUser("owner");

        assertNotNull(tours);
        assertEquals(1, tours.size());
        assertEquals("Vienna Walk", tours.get(0).getName());
    }

    @Test
    void getTourById_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.of(testTour));

        TourDTO dto = tourService.getTourById(100L, "owner");

        assertNotNull(dto);
        assertEquals("Vienna Walk", dto.getName());
    }

    @Test
    void getTourById_NotFound_ThrowsException() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(999L, testUser.getId())).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> tourService.getTourById(999L, "owner"));
    }

    @Test
    void createTour_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.save(any(Tour.class))).thenReturn(testTour);

        TourDTO created = tourService.createTour(tourDto, "owner");

        assertNotNull(created);
        assertEquals("Vienna Walk", created.getName());
        verify(tourRepository).save(any(Tour.class));
    }

    @Test
    void updateTour_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.of(testTour));
        when(tourRepository.save(any(Tour.class))).thenReturn(testTour);

        TourDTO updatedDto = TourDTO.builder()
                .name("Updated Name")
                .description("Updated desc")
                .fromLocation("Stephansplatz")
                .toLocation("Prater")
                .transportType("Walking")
                .distance(5.0)
                .estimatedTime(70.0)
                .build();

        TourDTO result = tourService.updateTour(100L, updatedDto, "owner");

        assertNotNull(result);
        assertEquals("Updated Name", result.getName());
    }

    @Test
    void deleteTour_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.of(testTour));

        tourService.deleteTour(100L, "owner");

        verify(tourRepository).delete(testTour);
    }

    @Test
    void deleteTour_NotOwned_ThrowsException() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> tourService.deleteTour(100L, "owner"));
        verify(tourRepository, never()).delete(any(Tour.class));
    }

    @Test
    void searchTours_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.searchByUserIdAndQuery(testUser.getId(), "Vienna")).thenReturn(List.of(testTour));

        List<TourDTO> results = tourService.searchTours("Vienna", "owner");

        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("Vienna Walk", results.get(0).getName());
    }

    @Test
    void exportToursAsJson_Success() throws Exception {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByUserId(testUser.getId())).thenReturn(List.of(testTour));

        String json = tourService.exportToursAsJson("owner");

        assertNotNull(json);
        assertTrue(json.contains("Vienna Walk"));
    }

    @Test
    void importToursFromJson_Success() {
        String json = "[\n" +
                "  {\n" +
                "    \"name\": \"Imported Tour\",\n" +
                "    \"fromLocation\": \"A\",\n" +
                "    \"toLocation\": \"B\",\n" +
                "    \"transportType\": \"Bike\"\n" +
                "  }\n" +
                "]";

        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        Tour importedTour = Tour.builder()
                .id(200L)
                .name("Imported Tour")
                .fromLocation("A")
                .toLocation("B")
                .transportType("Bike")
                .user(testUser)
                .build();
        when(tourRepository.save(any(Tour.class))).thenReturn(importedTour);

        List<TourDTO> imported = tourService.importToursFromJson(json, "owner");

        assertNotNull(imported);
        assertEquals(1, imported.size());
        assertEquals("Imported Tour", imported.get(0).getName());
    }
}
