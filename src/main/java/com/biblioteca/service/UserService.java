package com.biblioteca.service;

import com.biblioteca.dto.ChangePasswordRequest;
import com.biblioteca.dto.PageResponse;
import com.biblioteca.dto.UpdateProfileRequest;
import com.biblioteca.dto.UserResponse;
import com.biblioteca.entity.Role;
import com.biblioteca.entity.User;
import com.biblioteca.exception.BadRequestException;
import com.biblioteca.exception.NotFoundException;
import com.biblioteca.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CloudinaryService cloudinaryService;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       CloudinaryService cloudinaryService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.cloudinaryService = cloudinaryService;
    }

    // Usato anche dagli altri service per trovare l'utente loggato
    public User getByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    // Trasforma l'entity in DTO: la password non esce MAI
    public UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getPhone(),
                u.getProfileImageUrl(), u.getRole(), u.isActive(), u.getRegisteredAt());
    }

    public UserResponse getMe(String email) {
        return toResponse(getByEmail(email));
    }

    public UserResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = getByEmail(email);
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setPhone(request.phone());
        return toResponse(userRepository.save(user));
    }

    public void changePassword(String email, ChangePasswordRequest request) {
        User user = getByEmail(email);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new BadRequestException("Old password is not correct");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    // Immagine profilo: upload su Cloudinary e salvataggio dell'URL
    public UserResponse updateProfileImage(String email, MultipartFile file) {
        User user = getByEmail(email);
        String url = cloudinaryService.uploadImage(file, "biblioteca/profiles");
        user.setProfileImageUrl(url);
        return toResponse(userRepository.save(user));
    }

    // ---- Funzioni per l'ADMIN

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getAll(int page, int size) {
        Page<User> result = userRepository.findAll(PageRequest.of(page, size, Sort.by("registeredAt").descending()));

        List<UserResponse> content = new ArrayList<>();
        for (User u : result.getContent()) {
            content.add(toResponse(u));
        }
        return PageResponse.of(content, result);
    }

    public UserResponse getById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
        return toResponse(user);
    }

    public UserResponse changeRole(Long id, Role role, String adminEmail) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
        if (user.getEmail().equals(adminEmail)) {
            throw new BadRequestException("You cannot change your own role");
        }
        user.setRole(role);
        return toResponse(userRepository.save(user));
    }

    public UserResponse setActive(Long id, boolean active, String adminEmail) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User " + id + " not found"));
        if (user.getEmail().equals(adminEmail)) {
            throw new BadRequestException("You cannot disable your own account");
        }
        user.setActive(active);
        return toResponse(userRepository.save(user));
    }
}
