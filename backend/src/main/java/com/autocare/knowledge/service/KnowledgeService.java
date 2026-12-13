package com.autocare.knowledge.service;

import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.knowledge.dto.KnowledgeDtos;
import com.autocare.knowledge.model.ArticleCategory;
import com.autocare.knowledge.model.KnowledgeArticle;
import com.autocare.knowledge.model.ModerationStatus;
import com.autocare.knowledge.repository.KnowledgeArticleRepository;
import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import com.autocare.user.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class KnowledgeService {

    private final KnowledgeArticleRepository articleRepository;
    private final UserRepository userRepository;

    public KnowledgeService(KnowledgeArticleRepository articleRepository, UserRepository userRepository) {
        this.articleRepository = articleRepository;
        this.userRepository = userRepository;
    }

    public List<KnowledgeDtos.ArticleResponse> listPublished(ArticleCategory category, String search) {
        List<KnowledgeArticle> base = (category != null)
                ? articleRepository.findAllByCategoryAndModerationStatusAndPublishedTrueOrderByCreatedAtDesc(
                        category, ModerationStatus.APPROVED)
                : articleRepository.findAllByModerationStatusAndPublishedTrueOrderByCreatedAtDesc(
                        ModerationStatus.APPROVED);

        if (search == null || search.isBlank()) {
            return base.stream().map(KnowledgeDtos.ArticleResponse::from).toList();
        }
        String needle = search.trim().toLowerCase(Locale.ROOT);
        return base.stream()
                .filter(a -> containsIgnoreCase(a.getTitle(), needle)
                        || containsIgnoreCase(a.getSummary(), needle)
                        || containsIgnoreCase(a.getContent(), needle))
                .map(KnowledgeDtos.ArticleResponse::from)
                .toList();
    }

    public KnowledgeDtos.ArticleResponse getPublishedArticle(String idOrSlug) {
        KnowledgeArticle article = articleRepository.findById(idOrSlug)
                .or(() -> articleRepository.findBySlugIgnoreCase(idOrSlug))
                .filter(a -> a.isPublished() && a.getModerationStatus() == ModerationStatus.APPROVED)
                .orElseThrow(() -> new ResourceNotFoundException("Knowledge Hub article not found"));
        return KnowledgeDtos.ArticleResponse.from(article);
    }

    public KnowledgeDtos.ArticleResponse submitCommunityOrAuthorArticle(String userId, KnowledgeDtos.ArticleRequest request) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Author account not found"));

        KnowledgeArticle article = new KnowledgeArticle();
        article.setTitle(request.title().trim());
        article.setSlug(buildUniqueSlug(request.title()));
        article.setCategory(request.category());
        article.setSummary(request.summary() != null && !request.summary().isBlank()
                ? request.summary().trim()
                : buildSummary(request.content()));
        article.setContent(request.content().trim());
        article.setTags(cleanTags(request.tags()));
        article.setAuthorId(author.getId());
        article.setAuthorName(author.getFullName());
        article.setAuthorRole(author.getRole().name());

        if (author.getRole() == Role.ADMIN || author.getRole() == Role.MECHANIC) {
            article.setModerationStatus(ModerationStatus.APPROVED);
            article.setPublished(request.published() == null || request.published());
        } else {
            article.setModerationStatus(ModerationStatus.PENDING_MODERATION);
            article.setPublished(true);
        }

        return KnowledgeDtos.ArticleResponse.from(articleRepository.save(article));
    }

    public KnowledgeDtos.ArticleResponse markHelpful(String articleId) {
        KnowledgeArticle article = articleRepository.findById(articleId)
                .filter(a -> a.isPublished() && a.getModerationStatus() == ModerationStatus.APPROVED)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found"));
        article.setHelpfulCount(article.getHelpfulCount() + 1);
        return KnowledgeDtos.ArticleResponse.from(articleRepository.save(article));
    }

    public List<KnowledgeDtos.ArticleResponse> listAllForAdmin() {
        return articleRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(KnowledgeDtos.ArticleResponse::from)
                .toList();
    }

    public KnowledgeDtos.ArticleResponse updateArticle(String id, KnowledgeDtos.ArticleRequest request) {
        KnowledgeArticle article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found"));
        article.setTitle(request.title().trim());
        article.setCategory(request.category());
        article.setSummary(request.summary() != null && !request.summary().isBlank()
                ? request.summary().trim()
                : buildSummary(request.content()));
        article.setContent(request.content().trim());
        article.setTags(cleanTags(request.tags()));
        if (request.published() != null) {
            article.setPublished(request.published());
        }
        return KnowledgeDtos.ArticleResponse.from(articleRepository.save(article));
    }

    public KnowledgeDtos.ArticleResponse moderateArticle(String id, KnowledgeDtos.ModerateArticleRequest request) {
        KnowledgeArticle article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found"));
        article.setModerationStatus(request.moderationStatus());
        if (request.published() != null) {
            article.setPublished(request.published());
        } else if (request.moderationStatus() == ModerationStatus.REJECTED) {
            article.setPublished(false);
        }
        article.setModerationNotes(request.moderationNotes() != null && !request.moderationNotes().isBlank()
                ? request.moderationNotes().trim()
                : null);
        return KnowledgeDtos.ArticleResponse.from(articleRepository.save(article));
    }

    public void deleteArticle(String id) {
        if (!articleRepository.existsById(id)) {
            throw new ResourceNotFoundException("Article not found");
        }
        articleRepository.deleteById(id);
    }

    private String buildUniqueSlug(String title) {
        String base = title.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.isBlank()) base = "article";
        String candidate = base;
        if (articleRepository.findBySlugIgnoreCase(candidate).isPresent()) {
            candidate = base + "-" + UUID.randomUUID().toString().substring(0, 5);
        }
        return candidate;
    }

    private String buildSummary(String content) {
        String clean = content.trim().replaceAll("\\s+", " ");
        return clean.length() <= 180 ? clean : clean.substring(0, 177) + "...";
    }

    private List<String> cleanTags(List<String> tags) {
        if (tags == null) return List.of();
        return tags.stream().map(String::trim).filter(t -> !t.isBlank()).distinct().limit(8).toList();
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
