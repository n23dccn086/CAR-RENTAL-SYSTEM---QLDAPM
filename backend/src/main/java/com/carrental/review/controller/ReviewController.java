package com.carrental.review.controller;

import com.carrental.common.dto.ApiResponse;
import com.carrental.review.dto.ReviewReplyRequest;
import com.carrental.review.dto.ReviewReplyResponse;
import com.carrental.review.dto.ReviewThreadReplyRequest;
import com.carrental.review.dto.ReviewRequest;
import com.carrental.review.dto.ReviewResponse;
import com.carrental.review.service.ReviewService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class ReviewController {

    ReviewService reviewService;

    // ===== CONTRACT 8.1: TẠO ĐÁNH GIÁ =====

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReviewResponse> createReview(
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody ReviewRequest request) {
        log.info("REST: Create review for booking: {}", request.getBookingId());
        return ApiResponse.success("Cảm ơn bạn đã đánh giá",
                reviewService.createReview(userId, request));
    }

    // ===== CONTRACT 8.2 (ALIAS): DANH SÁCH ĐÁNH GIÁ CỦA XE =====

    @GetMapping("/cars/{carId}")
    public ApiResponse<Map<String, Object>> getReviewsByCar(
            @PathVariable Long carId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.success(reviewService.getCarReviews(carId, page, limit));
    }

    // ===== CONTRACT 8.3: CHỦ XE PHẢN HỒI ĐÁNH GIÁ =====

    @PostMapping("/{id}/reply")
    public ApiResponse<Void> replyToReview(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody ReviewReplyRequest request) {
        log.info("REST: Reply to review id: {}", id);
        reviewService.replyToReview(id, userId, request);
        return ApiResponse.success("Đã phản hồi", null);
    }

    // ===== KHÁCH TRẢ LỜI LẠI PHẢN HỒI CỦA CHỦ XE =====

    @PostMapping("/{id}/customer-reply")
    public ApiResponse<ReviewResponse> customerReplyToReview(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody ReviewReplyRequest request) {
        log.info("REST: Customer reply to review id: {}", id);
        return ApiResponse.success("Đã gửi trả lời",
                reviewService.customerReplyToReview(id, userId, request));
    }

    // ===== LUỒNG HỘI THOẠI KHÁCH <-> CHỦ XE (nhiều lượt) =====

    @GetMapping("/{id}/replies")
    public ApiResponse<List<ReviewReplyResponse>> getReplies(@PathVariable Long id) {
        return ApiResponse.success(reviewService.getReplies(id));
    }

    @PostMapping("/{id}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<List<ReviewReplyResponse>> addReply(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody ReviewThreadReplyRequest request) {
        log.info("REST: Add thread reply to review id: {}", id);
        return ApiResponse.success("Đã gửi phản hồi",
                reviewService.addReply(id, userId, request));
    }

    // ===== LEGACY / FRONTEND ENDPOINTS =====

    @GetMapping("/my")
    public ApiResponse<List<ReviewResponse>> getMyReviews(
            @RequestAttribute("userId") Long userId) {
        return ApiResponse.success(reviewService.getMyReviews(userId));
    }

    @GetMapping("/owner/{ownerId}")
    public ApiResponse<List<ReviewResponse>> getReviewsByOwner(
            @PathVariable Long ownerId) {
        return ApiResponse.success(reviewService.getReviewsByOwner(ownerId));
    }

    @GetMapping("/all")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<ReviewResponse>> getAllReviews() {
        return ApiResponse.success(reviewService.getAllReviews());
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteReview(
            @PathVariable Long id,
            @RequestAttribute("userId") Long userId) {
        reviewService.deleteReview(id, userId);
        return ApiResponse.success("Xóa đánh giá thành công", null);
    }
}