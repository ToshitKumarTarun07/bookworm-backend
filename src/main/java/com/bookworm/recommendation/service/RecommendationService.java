package com.bookworm.recommendation.service;

import com.bookworm.catalog.dto.BookSummaryDto;
import java.util.List;

/**
 * Port for recommendation strategies.
 * <p>
 * The current implementation ({@link RuleBasedRecommendationService}) is a simple affinity heuristic.
 * To plug in an ML/AI model later (collaborative filtering, embeddings, a watsonx.ai endpoint, ...), add
 * another implementation of this interface and mark it @Primary (or select it with a property). Nothing
 * else in the codebase needs to change.
 */
public interface RecommendationService {

    /** @param userId null for guests. Returns at most 10 books. */
    List<BookSummaryDto> recommend(Long userId);
}
