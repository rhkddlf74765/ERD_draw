package com.example.ERD_generator.controller;

import com.example.ERD_generator.applicationLayer.RelationalModelRegenerationResponse;
import com.example.ERD_generator.applicationLayer.RelationalModelRegenerationUseCase;
import com.example.ERD_generator.user.UserDetails;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/relational-models")
@RequiredArgsConstructor
@SecurityRequirement(name = "auth-token-cookie")
public class RelationalModelController {

    private final RelationalModelRegenerationUseCase regenerationUseCase;

    @PostMapping("/regenerate")
    public ResponseEntity<RelationalModelRegenerationResponse> regenerate(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long workspaceId
    ) {
        return ResponseEntity.ok(
                regenerationUseCase.regenerate(
                        userDetails.getId(),
                        workspaceId
                )
        );
    }
}
