package tourplanner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

import java.util.List;
import java.util.Map;

/**
 * Service for calling the OpenRouteService API.
 * Retrieves distance, estimated time, and route geometry (GeoJSON)
 * for display on the Leaflet map.
 */
@Service
public class OpenRouteApiService {

    private static final Logger logger = LogManager.getLogger(OpenRouteApiService.class);

    @Value("${ors.api.key}")
    private String apiKey;

    @Value("${ors.api.url}")
    private String apiUrl;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public OpenRouteApiService() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Geocode a place name to [longitude, latitude].
     */
    public double[] geocode(String place) {
        try {
            // ORS Geocoding API: Konvertiert einen Ortsnamen (z.B. "Geiselbergstraße") in Geo-Koordinaten.
            // boundary.country=AT: Schränkt die Suche strikt auf Österreich ein.
            // focus.point.lat/lon: Fokussiert die Suche auf Wien, um Verwechslungen mit gleichnamigen Orten/Straßen zu vermeiden.
            String url = apiUrl + "/geocode/search?api_key=" + apiKey
                    + "&text=" + place.replace(" ", "+") + "&size=1"
                    + "&boundary.country=AT&focus.point.lat=48.2082&focus.point.lon=16.3738";

            ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode coords = root.path("features").get(0).path("geometry").path("coordinates");

            // Koordinaten extrahieren: lon (Längengrad) an Index 0, lat (Breitengrad) an Index 1
            double lon = coords.get(0).asDouble();
            double lat = coords.get(1).asDouble();
            logger.info("Geocoded '{}' -> [{}, {}]", place, lon, lat);
            return new double[]{lon, lat};
        } catch (Exception e) {
            logger.error("Geocoding failed for '{}': {}", place, e.getMessage());
            throw new RuntimeException("Could not geocode location: " + place);
        }
    }

    /**
     * Get route info between two locations.
     * Returns a RouteInfo record with distance (km), duration (min), and GeoJSON geometry.
     */
    public RouteInfo getRoute(String fromLocation, String toLocation, String transportType) {
        try {
            // 1. Start- und Zielort über Geocoding in Koordinaten umwandeln
            double[] from = geocode(fromLocation);
            double[] to = geocode(toLocation);

            // 2. Transportart auf ORS-Profile abbilden (z.B. "cycling-regular" oder "foot-walking")
            String profile = mapTransportType(transportType);
            String url = apiUrl + "/v2/directions/" + profile + "/geojson";

            // 3. Request-Body mit Start- und Zielkoordinaten aufbauen
            Map<String, Object> body = Map.of(
                "coordinates", List.of(
                    List.of(from[0], from[1]),
                    List.of(to[0], to[1])
                )
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", apiKey);

            // 4. POST-Request an OpenRouteService senden, um den Routenverlauf (GeoJSON) abzufragen
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode summary = root.path("features").get(0).path("properties").path("summary");

            // Distanz (in Metern) und Dauer (in Sekunden) aus der API-Antwort lesen
            double distanceM = summary.path("distance").asDouble();
            double durationS = summary.path("duration").asDouble();

            // Die GeoJSON-Geometrie für das Zeichnen auf der Leaflet-Karte auslesen
            String geometry = root.path("features").get(0).path("geometry").toString();

            // Umrechnung in Kilometer (auf 1 Nachkommastelle gerundet)
            double distKm = Math.round(distanceM / 100.0) / 10.0;
            // Umrechnung in Minuten (auf 1 Nachkommastelle gerundet)
            double durationMin = Math.round(durationS / 6.0) / 10.0;

            logger.info("Route from '{}' to '{}': {} km, {} min", fromLocation, toLocation, distKm, durationMin);
            return new RouteInfo(distKm, durationMin, geometry);

        } catch (Exception e) {
            logger.warn("ORS route failed (using defaults): {}", e.getMessage());
            // Fallback, damit die App auch ohne ORS-Verbindung/Key benutzbar bleibt
            return new RouteInfo(0, 0, null);
        }
    }

    /** Map app transport type to ORS profile string */
    private String mapTransportType(String transportType) {
        return switch (transportType.toLowerCase()) {
            case "bike", "cycling" -> "cycling-regular";
            case "running", "walking", "hike" -> "foot-walking";
            case "car" -> "driving-car";
            default -> "foot-walking";
        };
    }

    /** Simple record to hold route results */
    public record RouteInfo(double distanceKm, double durationMin, String geoJson) {}
}
