package com.biblioteca.service;

import com.biblioteca.dto.PageResponse;
import com.biblioteca.dto.ReviewRequest;
import com.biblioteca.dto.ReviewResponse;
import com.biblioteca.entity.Item;
import com.biblioteca.entity.Review;
import com.biblioteca.entity.Role;
import com.biblioteca.entity.User;
import com.biblioteca.exception.ConflictException;
import com.biblioteca.exception.ForbiddenException;
import com.biblioteca.exception.NotFoundException;
import com.biblioteca.repository.ItemRepository;
import com.biblioteca.repository.LoanRepository;
import com.biblioteca.repository.ReviewRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ItemRepository itemRepository;
    private final LoanRepository loanRepository;
    private final UserService userService;

    public ReviewService(ReviewRepository reviewRepository, ItemRepository itemRepository,
                         LoanRepository loanRepository, UserService userService) {
        this.reviewRepository = reviewRepository;
        this.itemRepository = itemRepository;
        this.loanRepository = loanRepository;
        this.userService = userService;
    }

    // Solo chi ha preso in prestito l'oggetto puo' recensirlo, e una sola volta
    public ReviewResponse create(String email, Long itemId, ReviewRequest request) {
        User user = userService.getByEmail(email);
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item " + itemId + " not found"));

        if (!loanRepository.existsByUserAndItem(user, item)) {
            throw new ForbiddenException("You can review only items you have borrowed");
        }
        if (reviewRepository.existsByUserAndItem(user, item)) {
            throw new ConflictException("You already reviewed this item");
        }

        Review review = new Review();
        review.setUser(user);
        review.setItem(item);
        review.setRating(request.rating());
        review.setComment(request.comment());
        review.setCreatedAt(LocalDateTime.now());
        return toResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> listForItem(Long itemId, int page, int size) {
        if (!itemRepository.existsById(itemId)) {
            throw new NotFoundException("Item " + itemId + " not found");
        }
        Page<Review> result = reviewRepository.findByItemIdOrderByCreatedAtDesc(itemId, PageRequest.of(page, size));
        List<ReviewResponse> content = new ArrayList<>();
        for (Review r : result.getContent()) {
            content.add(toResponse(r));
        }
        return PageResponse.of(content, result);
    }

    // Puo' cancellare l'autore della recensione oppure un bibliotecario/admin (moderazione)
    public void delete(String email, Long reviewId) {
        User user = userService.getByEmail(email);
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new NotFoundException("Review " + reviewId + " not found"));

        boolean isOwner = review.getUser().getId().equals(user.getId());
        boolean isStaff = user.getRole() == Role.LIBRARIAN || user.getRole() == Role.ADMIN;
        if (!isOwner && !isStaff) {
            throw new ForbiddenException("You can delete only your own reviews");
        }
        reviewRepository.delete(review);
    }

    private ReviewResponse toResponse(Review r) {
        String name = r.getUser().getFirstName() + " " + r.getUser().getLastName();
        return new ReviewResponse(r.getId(), r.getItem().getId(), name, r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
