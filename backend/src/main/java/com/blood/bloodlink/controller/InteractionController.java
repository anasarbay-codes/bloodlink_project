package com.blood.bloodlink.controller;

import static com.blood.bloodlink.controller.DonorProfileController.noQuery;
import static com.blood.bloodlink.controller.DonorProfileController.response;

import com.blood.bloodlink.dto.ApiInput;
import com.blood.bloodlink.dto.InteractionDto.*;
import com.blood.bloodlink.dto.PageResponse;
import com.blood.bloodlink.enums.Role;
import com.blood.bloodlink.security.LocalAccountGuard;
import com.blood.bloodlink.service.InteractionService;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!donor-only")
@RequestMapping("/api/interactions")
public class InteractionController {
    private final InteractionService interactions;
    private final LocalAccountGuard accounts;

    public InteractionController(InteractionService interactions, LocalAccountGuard accounts) {
        this.interactions = interactions;
        this.accounts = accounts;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<InteractionView> create(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query,
                                           @RequestBody Map<String, Object> body) {
        noQuery(query);
        return response(201, interactions.create(actor(jwt), InteractionWrite.parse(body)));
    }

    @GetMapping
    ResponseEntity<PageResponse<InteractionView>> list(@AuthenticationPrincipal Jwt jwt,
                                                       @RequestParam MultiValueMap<String, String> query) {
        return response(200, interactions.list(actor(jwt), InteractionQuery.parse(query)));
    }

    @PatchMapping(path = "/{id}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<InteractionView> finish(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                           @RequestParam Map<String, String> query, @RequestBody Map<String, Object> body) {
        noQuery(query);
        return response(200, interactions.finish(actor(jwt), ApiInput.pathId(id), InteractionStatusPatch.parse(body)));
    }

    @GetMapping("/{id}/contact-share")
    ResponseEntity<ContactShareView> readContact(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                                  @RequestParam Map<String, String> query) {
        noQuery(query);
        return response(200, interactions.readContact(actor(jwt), ApiInput.pathId(id)));
    }

    @PutMapping(path = "/{id}/contact-share", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> replaceContact(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                         @RequestParam Map<String, String> query, @RequestBody Map<String, Object> body) {
        noQuery(query);
        interactions.replaceContact(actor(jwt), ApiInput.pathId(id), ContactShareWrite.parse(body));
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @DeleteMapping("/{id}/contact-share")
    ResponseEntity<Void> removeContact(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                        @RequestParam Map<String, String> query) {
        noQuery(query);
        interactions.removeContact(actor(jwt), ApiInput.pathId(id));
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    private long actor(Jwt jwt) { return accounts.requireRole(jwt, Role.USER).getId(); }
}
