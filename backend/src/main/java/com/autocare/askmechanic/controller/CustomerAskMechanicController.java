package com.autocare.askmechanic.controller;

import com.autocare.askmechanic.dto.AskMechanicDtos;
import com.autocare.askmechanic.service.AskMechanicService;
import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ask-mechanic/me")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerAskMechanicController {

    private final AskMechanicService askMechanicService;

    public CustomerAskMechanicController(AskMechanicService askMechanicService) {
        this.askMechanicService = askMechanicService;
    }

    @GetMapping
    public ApiResponse<List<AskMechanicDtos.QuestionResponse>> listMyQuestions(
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ApiResponse.ok(askMechanicService.listCustomerQuestions(currentUser.getUserId()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AskMechanicDtos.QuestionResponse>> submitQuestion(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AskMechanicDtos.CreateQuestionRequest request
    ) {
        AskMechanicDtos.QuestionResponse created =
                askMechanicService.submitQuestion(currentUser.getUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Question submitted to AutoCare workshop specialists", created));
    }
}
