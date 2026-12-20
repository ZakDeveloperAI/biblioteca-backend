package com.biblioteca.service;

import com.biblioteca.dto.FineResponse;
import com.biblioteca.dto.PageResponse;
import com.biblioteca.entity.Fine;
import com.biblioteca.entity.User;
import com.biblioteca.exception.ConflictException;
import com.biblioteca.exception.NotFoundException;
import com.biblioteca.repository.FineRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class FineService {

    private final FineRepository fineRepository;
    private final UserService userService;

    public FineService(FineRepository fineRepository, UserService userService) {
        this.fineRepository = fineRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public PageResponse<FineResponse> myFines(String email, int page, int size) {
        User user = userService.getByEmail(email);
        return toPage(fineRepository.findByUserOrderByCreatedAtDesc(user, PageRequest.of(page, size)));
    }

    @Transactional(readOnly = true)
    public PageResponse<FineResponse> all(int page, int size) {
        return toPage(fineRepository.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending())));
    }

    public FineResponse pay(Long id) {
        Fine fine = fineRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Fine " + id + " not found"));
        if (fine.isPaid()) {
            throw new ConflictException("This fine is already paid");
        }
        fine.setPaid(true);
        return toResponse(fineRepository.save(fine));
    }

    private PageResponse<FineResponse> toPage(Page<Fine> result) {
        List<FineResponse> content = new ArrayList<>();
        for (Fine f : result.getContent()) {
            content.add(toResponse(f));
        }
        return PageResponse.of(content, result);
    }

    private FineResponse toResponse(Fine f) {
        return new FineResponse(f.getId(), f.getLoan().getId(), f.getUser().getId(), f.getUser().getEmail(),
                f.getLoan().getItem().getTitle(), f.getAmount(), f.isPaid(), f.getCreatedAt());
    }
}
