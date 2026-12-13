package com.autocare.knowledge.dto;

import com.autocare.knowledge.model.ArticleCategory;
import com.autocare.knowledge.model.KnowledgeArticle;
import com.autocare.knowledge.model.ModerationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record KnowledgeDtos() {

    public record ArticleRequest(
            @NotBlank(message = "Title is required")
            @Size(min = 4, max = 160)
            String title,

            @NotNull(message = "Category is required")
            ArticleCategory category,

            @Size(max = 320)
            String summary,

            @NotBlank(message = "Article content is required")
            @Size(min = 15, max = 8000)
            String content,

            List<String> tags,

            Boolean published
    ) {
    }

    public record ModerateArticleRequest(
            @NotNull(message = "Moderation status is required")
            ModerationStatus moderationStatus,

            Boolean published,

            @Size(max = 300)
            String moderationNotes
    ) {
    }

    public record ArticleResponse(
            String id,
            String title,
            String slug,
            ArticleCategory category,
            String summary,
            String content,
            List<String> tags,
            String authorId,
            String authorName,
            String authorRole,
            ModerationStatus moderationStatus,
            String moderationNotes,
            boolean published,
            long helpfulCount,
            Instant createdAt
    ) {
        public static ArticleResponse from(KnowledgeArticle item) {
            return new ArticleResponse(
                    item.getId(),
                    item.getTitle(),
                    item.getSlug(),
                    item.getCategory(),
                    item.getSummary(),
                    item.getContent(),
                    item.getTags(),
                    item.getAuthorId(),
                    item.getAuthorName(),
                    item.getAuthorRole(),
                    item.getModerationStatus(),
                    item.getModerationNotes(),
                    item.isPublished(),
                    item.getHelpfulCount(),
                    item.getCreatedAt()
            );
        }
    }
}
