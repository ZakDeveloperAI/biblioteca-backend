package com.biblioteca.config;

import com.biblioteca.entity.Category;
import com.biblioteca.entity.Role;
import com.biblioteca.entity.User;
import com.biblioteca.repository.CategoryRepository;
import com.biblioteca.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

// Eseguito una volta all'avvio: crea l'admin iniziale (dal file .env) e qualche categoria di base
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    public DataSeeder(UserRepository userRepository, CategoryRepository categoryRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!adminEmail.isBlank() && !adminPassword.isBlank() && !userRepository.existsByEmail(adminEmail)) {
            User admin = new User();
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setFirstName("Admin");
            admin.setLastName("Biblioteca");
            admin.setRole(Role.ADMIN);
            admin.setActive(true);
            admin.setRegisteredAt(LocalDateTime.now());
            userRepository.save(admin);
            System.out.println("Admin user created: " + adminEmail);
        }

        if (categoryRepository.count() == 0) {
            String[] names = {"Fiction", "Science", "History", "Technology", "Movies", "Magazines"};
            for (String name : names) {
                Category c = new Category();
                c.setName(name);
                categoryRepository.save(c);
            }
        }
    }
}
