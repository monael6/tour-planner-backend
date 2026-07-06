package tourplanner.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TourModelTest {

    @Test
    void getPopularity_NoLogs_ReturnsNone() {
        Tour tour = Tour.builder().tourLogs(new ArrayList<>()).build();
        assertEquals("None", tour.getPopularity());
    }

    @Test
    void getPopularity_OneOrTwoLogs_ReturnsLow() {
        Tour tour = Tour.builder().tourLogs(List.of(
                TourLog.builder().build(),
                TourLog.builder().build()
        )).build();
        assertEquals("Low", tour.getPopularity());
    }

    @Test
    void getPopularity_ThreeToFiveLogs_ReturnsMedium() {
        Tour tour = Tour.builder().tourLogs(List.of(
                TourLog.builder().build(),
                TourLog.builder().build(),
                TourLog.builder().build()
        )).build();
        assertEquals("Medium", tour.getPopularity());
    }

    @Test
    void getPopularity_MoreThanFiveLogs_ReturnsHigh() {
        Tour tour = Tour.builder().tourLogs(List.of(
                TourLog.builder().build(),
                TourLog.builder().build(),
                TourLog.builder().build(),
                TourLog.builder().build(),
                TourLog.builder().build(),
                TourLog.builder().build()
        )).build();
        assertEquals("High", tour.getPopularity());
    }

    @Test
    void getChildFriendliness_NoLogs_ReturnsUnknown() {
        Tour tour = Tour.builder().tourLogs(new ArrayList<>()).build();
        assertEquals("Unknown", tour.getChildFriendliness());
    }

    @Test
    void getChildFriendliness_EasyShortLog_ReturnsHigh() {
        Tour tour = Tour.builder().tourLogs(List.of(
                TourLog.builder()
                        .difficulty("Easy")
                        .totalDistance(3.0)
                        .totalTime(30.0)
                        .build()
        )).build();
        assertEquals("High", tour.getChildFriendliness());
    }

    @Test
    void getChildFriendliness_MediumLog_ReturnsMedium() {
        Tour tour = Tour.builder().tourLogs(List.of(
                TourLog.builder()
                        .difficulty("Easy")
                        .totalDistance(6.0)
                        .totalTime(70.0)
                        .build()
        )).build();
        assertEquals("Medium", tour.getChildFriendliness());
    }

    @Test
    void getChildFriendliness_HardLog_ReturnsLow() {
        Tour tour = Tour.builder().tourLogs(List.of(
                TourLog.builder()
                        .difficulty("Hard")
                        .totalDistance(3.0)
                        .totalTime(30.0)
                        .build()
        )).build();
        assertEquals("Low", tour.getChildFriendliness());
    }

    @Test
    void getChildFriendliness_VeryLongLog_ReturnsLow() {
        Tour tour = Tour.builder().tourLogs(List.of(
                TourLog.builder()
                        .difficulty("Easy")
                        .totalDistance(15.0)
                        .totalTime(130.0)
                        .build()
        )).build();
        assertEquals("Low", tour.getChildFriendliness());
    }
}
