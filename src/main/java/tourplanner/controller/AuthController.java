package tourplanner.controller;

import jakarta.validation.Valid;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;
import tourplanner.dto.AuthDTO;
import tourplanner.model.User;
import tourplanner.security.JwtUtil;
import tourplanner.service.UserService;

/**
 * Presentation Layer: Authentication Controller.
 * Handles user registration and login.
 * Public endpoints – no JWT required.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger logger = LogManager.getLogger(AuthController.class);

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    public AuthController(UserService userService, JwtUtil jwtUtil,
                          AuthenticationManager authenticationManager) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
    }

    /**
     * POST /api/auth/register
     * Register a new user account.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody AuthDTO.RegisterRequest request) {
        logger.info("Register request for username: {}", request.getUsername());
        User user = userService.register(request);
        String token = jwtUtil.generateToken(user.getUsername());
        return ResponseEntity.ok(new AuthDTO.AuthResponse(token, user.getUsername(), user.getId()));
    }

    /**
     * POST /api/auth/login
     * Login with username + password, returns JWT token.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthDTO.LoginRequest request) {
        logger.info("Login attempt for username: {}", request.getUsername());
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
            User user = userService.findByUsername(request.getUsername());
            String token = jwtUtil.generateToken(user.getUsername());
            logger.info("Login successful for: {}", request.getUsername());
            return ResponseEntity.ok(new AuthDTO.AuthResponse(token, user.getUsername(), user.getId()));
        } catch (AuthenticationException e) {
            logger.warn("Login failed for: {} - {}", request.getUsername(), e.getMessage());
            return ResponseEntity.status(401).body(java.util.Map.of("message", "Invalid username or password"));
        }
    }
}
