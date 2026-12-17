package com.bookworm.recommendation.controller;

import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.recommendation.service.RecommendationService;
import com.bookworm.security.AuthUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendations;

    /** Public: guests get bestsellers, logged-in users get history-based picks. */
    @GetMapping("/recommendations")
    public List<BookSummaryDto> recommend(@AuthenticationPrincipal AuthUser auth) {
        return recommendations.recommend(auth == null ? null : auth.getId());
    }
}
