package com.biblioteca.service;

import com.biblioteca.dto.AuthResponse;
import com.biblioteca.dto.LoginRequest;
import com.biblioteca.dto.RegisterRequest;
import com.biblioteca.entity.Role;
import com.biblioteca.entity.User;
import com.biblioteca.exception.ConflictException;
import com.biblioteca.exception.UnauthorizedException;
import com.biblioteca.repository.UserRepository;
import com.biblioteca.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserService userService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, UserService userService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userService = userService;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email already registered");
        }

        User user = new User();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password())); // salviamo solo l'hash
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(request.phone());
        user.setRole(Role.USER); // chi si registra e' sempre USER; solo l'ADMIN puo' cambiare il ruolo
        user.setActive(true);
        user.setRegisteredAt(LocalDateTime.now());
        userRepository.save(user);

        return new AuthResponse(jwtService.generateToken(user), "Bearer", userService.toResponse(user));
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        Optional<User> found = userRepository.findByEmail(email);

        // Stesso messaggio per "email sbagliata" e "password sbagliata": non riveliamo quali email esistono
        if (found.isEmpty() || !passwordEncoder.matches(request.password(), found.get().getPassword())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        User user = found.get();
        if (!user.isActive()) {
            throw new UnauthorizedException("This account has been disabled");
        }

        return new AuthResponse(jwtService.generateToken(user), "Bearer", userService.toResponse(user));
    }
}
