package com.autocare.askmechanic.controller;

import com.autocare.askmechanic.dto.AskMechanicDtos;
import com.autocare.askmechanic.service.AskMechanicService;
import com.autocare.common.api.ApiResponse;
import com.autocare.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mechanic-qa")
@PreAuthorize("hasAnyRole('ADMIN', 'MECHANIC')")
public class MechanicQaController {

    private final AskMechanicService askMechanicService;

    public MechanicQaController(AskMechanicService askMechanicService) {
        this.askMechanicService = askMechanicService;
    }

    @GetMapping("/questions")
    public ApiResponse<List<AskMechanicDtos.QuestionResponse>> listAll() {
        return ApiResponse.ok(askMechanicService.listAllQuestions());
    }

    @PostMapping("/questions/{questionId}/reply")
    public ApiResponse<AskMechanicDtos.QuestionResponse> reply(
            @PathVariable String questionId,
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody AskMechanicDtos.ReplyQuestionRequest request
    ) {
        return ApiResponse.ok(
                "Response posted to customer question",
                askMechanicService.replyToQuestion(questionId, currentUser.getUserId(), request)
        );
    }
}
