package tourplanner.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tourplanner.dto.TourLogDTO;
import tourplanner.model.Tour;
import tourplanner.model.TourLog;
import tourplanner.model.User;
import tourplanner.repository.TourLogRepository;
import tourplanner.repository.TourRepository;
import tourplanner.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TourLogServiceTest {

    @Mock
    private TourLogRepository tourLogRepository;

    @Mock
    private TourRepository tourRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TourLogService tourLogService;

    private User testUser;
    private Tour testTour;
    private TourLog testLog;
    private TourLogDTO logDto;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("owner")
                .email("owner@mail.com")
                .password("hashed")
                .build();

        testTour = Tour.builder()
                .id(100L)
                .name("Vienna Walk")
                .user(testUser)
                .build();

        testLog = TourLog.builder()
                .id(500L)
                .dateTime(LocalDateTime.of(2024, 6, 22, 12, 0))
                .comment("Great day")
                .difficulty("Easy")
                .totalDistance(4.5)
                .totalTime(60.0)
                .rating(5)
                .tour(testTour)
                .build();

        logDto = TourLogDTO.builder()
                .dateTime(LocalDateTime.of(2024, 6, 22, 12, 0))
                .comment("Great day")
                .difficulty("Easy")
                .totalDistance(4.5)
                .totalTime(60.0)
                .rating(5)
                .build();
    }

    @Test
    void getLogsForTour_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.of(testTour));
        when(tourLogRepository.findByTourId(100L)).thenReturn(List.of(testLog));

        List<TourLogDTO> logs = tourLogService.getLogsForTour(100L, "owner");

        assertNotNull(logs);
        assertEquals(1, logs.size());
        assertEquals("Great day", logs.get(0).getComment());
    }

    @Test
    void createLog_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.of(testTour));
        when(tourLogRepository.save(any(TourLog.class))).thenReturn(testLog);

        TourLogDTO created = tourLogService.createLog(100L, logDto, "owner");

        assertNotNull(created);
        assertEquals("Great day", created.getComment());
        verify(tourLogRepository).save(any(TourLog.class));
    }

    @Test
    void updateLog_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.of(testTour));
        when(tourLogRepository.findByIdAndTourId(500L, 100L)).thenReturn(Optional.of(testLog));
        when(tourLogRepository.save(any(TourLog.class))).thenReturn(testLog);

        TourLogDTO updatedDto = TourLogDTO.builder()
                .dateTime(LocalDateTime.of(2024, 6, 22, 12, 0))
                .comment("Better comment")
                .difficulty("Medium")
                .totalDistance(5.0)
                .totalTime(65.0)
                .rating(4)
                .build();

        TourLogDTO result = tourLogService.updateLog(100L, 500L, updatedDto, "owner");

        assertNotNull(result);
        assertEquals("Better comment", result.getComment());
        assertEquals("Medium", result.getDifficulty());
    }

    @Test
    void deleteLog_Success() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.of(testTour));
        when(tourLogRepository.findByIdAndTourId(500L, 100L)).thenReturn(Optional.of(testLog));

        tourLogService.deleteLog(100L, 500L, "owner");

        verify(tourLogRepository).delete(testLog);
    }

    @Test
    void getLogsForTour_NotOwnedTour_ThrowsException() {
        when(userRepository.findByUsername("owner")).thenReturn(Optional.of(testUser));
        when(tourRepository.findByIdAndUserId(100L, testUser.getId())).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> tourLogService.getLogsForTour(100L, "owner"));
    }
}
