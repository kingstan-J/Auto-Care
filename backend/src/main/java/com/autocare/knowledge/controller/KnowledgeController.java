package com.autocare.knowledge.controller;

import com.autocare.common.api.ApiResponse;
import com.autocare.knowledge.dto.KnowledgeDtos;
import com.autocare.knowledge.model.ArticleCategory;
import com.autocare.knowledge.service.KnowledgeService;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @GetMapping
    public ApiResponse<List<KnowledgeDtos.ArticleResponse>> listPublished(
            @RequestParam(value = "category", required = false) ArticleCategory category,
            @RequestParam(value = "search", required = false) String search
    ) {
        return ApiResponse.ok(knowledgeService.listPublished(category, search));
    }

    @GetMapping("/{idOrSlug}")
    public ApiResponse<KnowledgeDtos.ArticleResponse> getOne(@PathVariable String idOrSlug) {
        return ApiResponse.ok(knowledgeService.getPublishedArticle(idOrSlug));
    }

    @PostMapping("/{articleId}/helpful")
    public ApiResponse<KnowledgeDtos.ArticleResponse> markHelpful(@PathVariable String articleId) {
        return ApiResponse.ok(knowledgeService.markHelpful(articleId));
    }

    @PostMapping("/submit")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<KnowledgeDtos.ArticleResponse>> submitArticle(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody KnowledgeDtos.ArticleRequest request
    ) {
        KnowledgeDtos.ArticleResponse created =
                knowledgeService.submitCommunityOrAuthorArticle(currentUser.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Submission received", created));
    }
}
