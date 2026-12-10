package com.blood.bloodlink.controller;

import static com.blood.bloodlink.controller.DonorProfileController.noQuery;
import static com.blood.bloodlink.controller.DonorProfileController.response;

import com.blood.bloodlink.dto.ApiInput;
import com.blood.bloodlink.dto.ModerationDto.*;
import com.blood.bloodlink.dto.PageQuery;
import com.blood.bloodlink.dto.PageResponse;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.security.LocalAccountGuard;
import com.blood.bloodlink.service.ModerationService;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!donor-only")
@RequestMapping("/api")
public class ModerationController {
    private final ModerationService moderation;
    private final LocalAccountGuard accounts;

    public ModerationController(ModerationService moderation, LocalAccountGuard accounts) {
        this.moderation = moderation;
        this.accounts = accounts;
    }

    @PostMapping(path = "/reports", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Report> create(@AuthenticationPrincipal Jwt jwt, @RequestParam Map<String, String> query,
                                    @RequestBody Map<String, Object> body) {
        noQuery(query);
        ApiInput.fields(body, "targetType", "targetId", "reason");
        long reporter = accounts.requireRole(jwt, Role.USER).getId();
        return response(201, moderation.report(reporter, ApiInput.enumValue(body.get("targetType"), ReportTargetType.class),
                ApiInput.bodyId(body.get("targetId")), ApiInput.text(body.get("reason"), 500, true)));
    }

    @GetMapping("/admin/reports")
    ResponseEntity<PageResponse<Report>> list(@RequestParam MultiValueMap<String, String> query) {
        var page = PageQuery.parse(query, Set.of("status"));
        String status = query.getFirst("status");
        return response(200, moderation.list(page, status == null ? null : ApiInput.enumValue(status, ReportStatus.class)));
    }

    @GetMapping("/admin/reports/{id}/target")
    ResponseEntity<Target> target(@PathVariable String id, @RequestParam Map<String, String> query) {
        noQuery(query);
        return response(200, moderation.target(ApiInput.pathId(id)));
    }

    @PatchMapping(path = "/admin/reports/{id}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Report> resolve(@PathVariable String id, @RequestParam Map<String, String> query,
                                     @RequestBody Map<String, Object> body) {
        noQuery(query);
        ApiInput.fields(body, "status");
        var status = ApiInput.enumValue(body.get("status"), ReportStatus.class);
        if (status == ReportStatus.PENDING) throw ApiInput.invalid();
        return response(200, moderation.resolve(ApiInput.pathId(id), status));
    }

    @PatchMapping(path = "/admin/donors/{id}/visibility", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<DonorVisibility> donor(@PathVariable String id, @RequestParam Map<String, String> query,
                                            @RequestBody Map<String, Object> body) {
        noQuery(query);
        ApiInput.fields(body, "moderatedHidden");
        return response(200, moderation.donorVisibility(ApiInput.pathId(id), ApiInput.requiredBoolean(body, "moderatedHidden")));
    }

    @PatchMapping(path = "/admin/requests/{id}/visibility", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<RequestVisibility> request(@PathVariable String id, @RequestParam Map<String, String> query,
                                                @RequestBody Map<String, Object> body) {
        noQuery(query);
        ApiInput.fields(body, "moderatedHidden");
        return response(200, moderation.requestVisibility(ApiInput.pathId(id), ApiInput.requiredBoolean(body, "moderatedHidden")));
    }

    @PatchMapping(path = "/admin/users/{id}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AccountState> account(@PathVariable String id, @RequestParam Map<String, String> query,
                                           @RequestBody Map<String, Object> body) {
        noQuery(query);
        ApiInput.fields(body, "accountStatus");
        return response(200, moderation.accountStatus(ApiInput.pathId(id),
                ApiInput.enumValue(body.get("accountStatus"), AccountStatus.class)));
    }
}
