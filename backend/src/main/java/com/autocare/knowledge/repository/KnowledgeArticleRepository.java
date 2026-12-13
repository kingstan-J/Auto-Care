package com.autocare.knowledge.repository;

import com.autocare.knowledge.model.ArticleCategory;
import com.autocare.knowledge.model.KnowledgeArticle;
import com.autocare.knowledge.model.ModerationStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface KnowledgeArticleRepository extends MongoRepository<KnowledgeArticle, String> {

    List<KnowledgeArticle> findAllByModerationStatusAndPublishedTrueOrderByCreatedAtDesc(ModerationStatus status);

    List<KnowledgeArticle> findAllByCategoryAndModerationStatusAndPublishedTrueOrderByCreatedAtDesc(
            ArticleCategory category,
            ModerationStatus status
    );

    List<KnowledgeArticle> findAllByOrderByCreatedAtDesc();

    Optional<KnowledgeArticle> findBySlugIgnoreCase(String slug);
}
