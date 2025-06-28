package com.srivar.ticketbooking.service;

import com.srivar.ticketbooking.dto.AuthResponse;
import com.srivar.ticketbooking.dto.LoginRequest;
import com.srivar.ticketbooking.dto.RegisterRequest;
import com.srivar.ticketbooking.entity.Role;
import com.srivar.ticketbooking.entity.User;
import com.srivar.ticketbooking.exception.EmailAlreadyExistsException;
import com.srivar.ticketbooking.repository.UserRepository;
import com.srivar.ticketbooking.security.CustomUserDetails;
import com.srivar.ticketbooking.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyExistsException(normalizedEmail);
        }

        // Always assign USER role on the server; never trust role input from clients.
        User user = new User(
            request.name().trim(),
            normalizedEmail,
            passwordEncoder.encode(request.password()),
            Role.USER
        );
        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);

        return buildResponse(saved, token);
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        User user = principal.getUser();
        String token = jwtService.generateToken(user);

        return buildResponse(user, token);
    }

    private AuthResponse buildResponse(User user, String token) {
        return new AuthResponse(
            token,
            "Bearer",
            jwtService.getExpirationMs(),
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getRole().name()
        );
    }
}
