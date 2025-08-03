package com.srivar.ticketbooking;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.srivar.ticketbooking.entity.Role;
import com.srivar.ticketbooking.entity.User;
import com.srivar.ticketbooking.repository.BookingRepository;
import com.srivar.ticketbooking.repository.EventRepository;
import com.srivar.ticketbooking.repository.SeatRepository;
import com.srivar.ticketbooking.repository.UserRepository;
import com.srivar.ticketbooking.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAccessTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private SeatRepository seatRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;

    private String userToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        User normalUser = userRepository.save(new User("User", "user@example.com", passwordEncoder.encode("secret123"), Role.USER));
        User adminUser = userRepository.save(new User("Admin", "admin@example.com", passwordEncoder.encode("secret123"), Role.ADMIN));
        userToken = jwtService.generateToken(normalUser);
        adminToken = jwtService.generateToken(adminUser);
    }

    @AfterEach
    void tearDown() {
        bookingRepository.deleteAll();
        seatRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void normalUserCannotCreateEvent() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
            "name", "Music Night",
            "venue", "City Arena",
            "eventDate", LocalDateTime.now().plusDays(10).toString()
        ));

        mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateEvent() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
            "name", "Music Night",
            "venue", "City Arena",
            "eventDate", LocalDateTime.now().plusDays(10).toString()
        ));

        mockMvc.perform(post("/api/events")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Music Night"));
    }

    @Test
    void registerAlwaysAssignsUserRole() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of(
            "name", "New User",
            "email", "newuser@example.com",
            "password", "password123",
            "role", "ADMIN"
        ));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("USER"));
    }
}
