package com.autocare.knowledge.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.knowledge.dto.KnowledgeDtos;
import com.autocare.knowledge.service.KnowledgeService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/knowledge")
@PreAuthorize("hasRole('ADMIN')")
public class AdminKnowledgeController {

    private final KnowledgeService knowledgeService;

    public AdminKnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @GetMapping
    public ApiResponse<List<KnowledgeDtos.ArticleResponse>> listAll() {
        return ApiResponse.ok(knowledgeService.listAllForAdmin());
    }

    @PostMapping
    public ResponseEntity<ApiResponse<KnowledgeDtos.ArticleResponse>> createArticle(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody KnowledgeDtos.ArticleRequest request
    ) {
        KnowledgeDtos.ArticleResponse created =
                knowledgeService.submitCommunityOrAuthorArticle(currentUser.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Knowledge article published", created));
    }

    @PutMapping("/{articleId}")
    public ApiResponse<KnowledgeDtos.ArticleResponse> updateArticle(
            @PathVariable String articleId,
            @Valid @RequestBody KnowledgeDtos.ArticleRequest request
    ) {
        return ApiResponse.ok("Article updated", knowledgeService.updateArticle(articleId, request));
    }

    @PatchMapping("/{articleId}/moderate")
    public ApiResponse<KnowledgeDtos.ArticleResponse> moderateArticle(
            @PathVariable String articleId,
            @Valid @RequestBody KnowledgeDtos.ModerateArticleRequest request
    ) {
        return ApiResponse.ok("Moderation decision saved", knowledgeService.moderateArticle(articleId, request));
    }

    @DeleteMapping("/{articleId}")
    public ApiResponse<Void> deleteArticle(@PathVariable String articleId) {
        knowledgeService.deleteArticle(articleId);
        return ApiResponse.ok("Article removed", null);
    }
}
