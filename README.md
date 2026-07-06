# Tour Planner Backend

This is the Spring Boot backend for the Tour Planner semester project.

The backend provides tour data through a REST API.  
The Angular frontend communicates with this backend using HTTP and JSON.

## Technologies

- Java
- Spring Boot
- Maven
- REST API
- JSON

## Features

- Get all tours
- Get one tour by id
- Create a new tour
- CORS enabled for Angular frontend
- In-memory data storage for the intermediate submission

## API Endpoints

Get all tours:

GET http://localhost:8080/api/tours

Get one tour by id:

GET http://localhost:8080/api/tours/{id}

Create a new tour:

POST http://localhost:8080/api/tours

## How to Start the Backend

Open a terminal in the backend project folder:

cd ~/Desktop/tour-planner-backend

Start the Spring Boot application:

./mvnw spring-boot:run

The backend runs on:

http://localhost:8080

## Project Status

All planned features for the final submission have been implemented:

- PostgreSQL database integration
- JPA / Hibernate for data persistence
- CRUD operations for tours and tour logs
- Computed attributes (popularity & child-friendliness)
- Map integration (Leaflet + OpenRouteService API)
- PDF report generation (single tour report & summary report)
- JSON import and export for tours
- Unit tests (JUnit & Mockito)
- Logging with Log4j2
- JWT authentication for users