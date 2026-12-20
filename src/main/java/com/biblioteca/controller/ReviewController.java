package com.biblioteca.controller;

import com.biblioteca.dto.PageResponse;
import com.biblioteca.dto.ReviewRequest;
import com.biblioteca.dto.ReviewResponse;
import com.biblioteca.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // Lettura pubblica
    @GetMapping("/api/items/{itemId}/reviews")
    public PageResponse<ReviewResponse> list(@PathVariable Long itemId,
                                             @RequestParam(defaultValue = "0") @Min(0) int page,
                                             @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return reviewService.listForItem(itemId, page, size);
    }

    @PostMapping("/api/items/{itemId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse create(Authentication authentication, @PathVariable Long itemId,
                                 @Valid @RequestBody ReviewRequest request) {
        return reviewService.create(authentication.getName(), itemId, request);
    }

    @DeleteMapping("/api/reviews/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable Long id) {
        reviewService.delete(authentication.getName(), id);
    }
}
