package com.blood.bloodlink.controller;

import com.blood.bloodlink.dto.*;
import com.blood.bloodlink.enums.BloodType;
import com.blood.bloodlink.enums.Role;
import com.blood.bloodlink.security.LocalAccountGuard;
import com.blood.bloodlink.service.DonorProfileService;
import java.util.Map;
import java.util.Set;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/donors")
public class DonorProfileController {
    private final DonorProfileService profiles;
    private final LocalAccountGuard accounts;

    public DonorProfileController(DonorProfileService profiles, LocalAccountGuard accounts) {
        this.profiles = profiles;
        this.accounts = accounts;
    }

    @GetMapping("/me")
    ResponseEntity<DonorDto.Own> own(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query) {
        noQuery(query);
        return response(200, profiles.own(actor(jwt)));
    }

    @PutMapping(path = "/me", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<DonorDto.Own> save(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query,
                                       @RequestBody Map<String, Object> body) {
        noQuery(query);
        var saved = profiles.save(actor(jwt), DonorDto.Write.parse(body));
        return response(saved.created() ? 201 : 200, saved.profile());
    }

    @PatchMapping(path = "/me/availability", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<DonorDto.Own> availability(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query,
                                               @RequestBody Map<String, Object> body) {
        noQuery(query);
        ApiInput.fields(body, "available");
        return response(200, profiles.availability(actor(jwt), ApiInput.requiredBoolean(body, "available")));
    }

    @PatchMapping(path = "/me/visibility", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<DonorDto.Own> visibility(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query,
                                             @RequestBody Map<String, Object> body) {
        noQuery(query);
        ApiInput.fields(body, "published");
        return response(200, profiles.visibility(actor(jwt), ApiInput.requiredBoolean(body, "published")));
    }

    @GetMapping
    ResponseEntity<PageResponse<DonorDto.View>> list(@RequestParam MultiValueMap<String, String> query) {
        var page = PageQuery.parse(query, Set.of("bloodType", "city"));
        String blood = query.getFirst("bloodType");
        BloodType type = blood == null ? null : ApiInput.enumValue(blood, BloodType.class);
        String city = query.containsKey("city") ? ApiInput.text(query.getFirst("city"), 100, true) : null;
        return response(200, profiles.list(page, type, city));
    }

    @GetMapping("/{userId}")
    ResponseEntity<DonorDto.View> show(@PathVariable String userId, @RequestParam Map<String, String> query) {
        noQuery(query);
        return response(200, profiles.detail(ApiInput.pathId(userId)));
    }

    private long actor(Jwt jwt) { return accounts.requireRole(jwt, Role.USER).getId(); }

    static void noQuery(Map<String, String> query) {
        if (!query.isEmpty()) throw ApiInput.invalid();
    }

    static <T> ResponseEntity<T> response(int status, T body) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(body);
    }
}
