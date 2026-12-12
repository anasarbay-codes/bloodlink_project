package com.blood.bloodlink.controller;

import static com.blood.bloodlink.controller.DonorProfileController.noQuery;
import static com.blood.bloodlink.controller.DonorProfileController.response;

import com.blood.bloodlink.dto.ApiInput;
import com.blood.bloodlink.dto.BloodRequestDto.*;
import com.blood.bloodlink.dto.PageResponse;
import com.blood.bloodlink.enums.Role;
import com.blood.bloodlink.security.LocalAccountGuard;
import com.blood.bloodlink.service.BloodRequestService;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!donor-only")
@RequestMapping("/api/requests")
public class BloodRequestController {
    private final BloodRequestService requests;
    private final LocalAccountGuard accounts;

    public BloodRequestController(BloodRequestService requests, LocalAccountGuard accounts) {
        this.requests = requests;
        this.accounts = accounts;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<RequestOwn> create(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query,
                                      @RequestBody Map<String, Object> body) {
        noQuery(query);
        return response(201, requests.create(actor(jwt), RequestWrite.parse(body)));
    }

    @GetMapping
    ResponseEntity<PageResponse<RequestView>> list(@RequestParam MultiValueMap<String, String> query) {
        return response(200, requests.list(Search.parse(query)));
    }

    @GetMapping("/me")
    ResponseEntity<PageResponse<RequestOwn>> owned(@AuthenticationPrincipal Jwt jwt,
                                                   @RequestParam MultiValueMap<String, String> query) {
        return response(200, requests.listOwned(actor(jwt), Search.parse(query)));
    }

    @GetMapping("/{id}")
    ResponseEntity<Detail> detail(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                  @RequestParam Map<String, String> query) {
        noQuery(query);
        return response(200, requests.detail(actor(jwt), ApiInput.pathId(id)));
    }

    @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<RequestOwn> replace(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                       @RequestParam Map<String, String> query, @RequestBody Map<String, Object> body) {
        noQuery(query);
        return response(200, requests.replace(actor(jwt), ApiInput.pathId(id), RequestWrite.parse(body)));
    }

    @PatchMapping(path = "/{id}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<RequestOwn> finish(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
                                      @RequestParam Map<String, String> query, @RequestBody Map<String, Object> body) {
        noQuery(query);
        return response(200, requests.finish(actor(jwt), ApiInput.pathId(id), RequestStatusPatch.parse(body)));
    }

    private long actor(Jwt jwt) {
        return accounts.requireRole(jwt, Role.USER).getId();
    }
}
