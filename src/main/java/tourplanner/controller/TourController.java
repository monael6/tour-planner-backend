package tourplanner.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tourplanner.model.Tour;

@RestController
@RequestMapping("/api/tours")
@CrossOrigin(origins = "http://localhost:4200")
public class TourController {

    private final List<Tour> tours = new ArrayList<>();
    private Long nextId = 3L;

    public TourController() {
        tours.add(new Tour(
                1L,
                "Vienna City Walk",
                "Walking through Vienna",
                "Stephansplatz",
                "Prater",
                "Walking",
                4.5
        ));

        tours.add(new Tour(
                2L,
                "Danube Bike Tour",
                "Bike tour near the Danube",
                "Donauinsel",
                "Klosterneuburg",
                "Bike",
                15
        ));
    }

    @GetMapping
    public List<Tour> getTours() {
        return tours;
    }

    @GetMapping("/{id}")
    public Tour getTourById(@PathVariable Long id) {
        return tours.stream()
                .filter(tour -> tour.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    @PostMapping
    public Tour createTour(@RequestBody Tour tour) {
        tour.setId(nextId);
        nextId++;
        tours.add(tour);
        return tour;
    }
}