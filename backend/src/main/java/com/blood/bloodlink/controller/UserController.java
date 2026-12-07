package com.blood.bloodlink.controller;

import com.blood.bloodlink.dto.*;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.service.UserService;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;
    public UserController(UserService users) { this.users = users; }

    @GetMapping("/me")
    ResponseEntity<UserResponse> me(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query) {
        rejectQuery(query);
        return response(200, users.me(jwt));
    }

    @PostMapping("/onboarding")
    ResponseEntity<UserResponse> onboarding(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query,
                                            @RequestBody Map<String, Object> body) {
        rejectQuery(query);
        var result = users.onboard(jwt, OnboardingRequest.parse(body));
        return response(result.created() ? 201 : 200, result.user());
    }

    @PatchMapping("/me/mode")
    ResponseEntity<UserResponse> mode(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query,
                                      @RequestBody Map<String, Object> body) {
        rejectQuery(query);
        return response(200, users.changeMode(jwt, ModeRequest.parse(body)));
    }

    private void rejectQuery(Map<String, String> query) {
        if (!query.isEmpty()) throw new ApiException(400, "VALIDATION_ERROR", "Paramètres inattendus.");
    }

    private ResponseEntity<UserResponse> response(int status, UserResponse user) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(user);
    }
}
