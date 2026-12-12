package com.blood.bloodlink.service;

import com.blood.bloodlink.dto.ModerationDto.*;
import com.blood.bloodlink.dto.PageQuery;
import com.blood.bloodlink.dto.PageResponse;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.repository.UserRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.ZoneOffset;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageImpl;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ModerationService {
    private static final String VISIBLE_DONOR = """
            exists (select 1 from donor_profiles d join users u on u.id = d.user_id
                    where d.user_id = :target and d.published and d.available
                    and not d.moderated_hidden and u.account_status = 'ACTIVE')
            """;
    private static final String VISIBLE_REQUEST = """
            exists (select 1 from blood_requests r join users u on u.id = r.requester_id
                    where r.id = :target and r.status = 'OPEN' and not r.moderated_hidden
                    and u.account_status = 'ACTIVE')
            """;
    private static final String KNOWN_USER = """
            exists (select 1 from users u where u.id = :target and u.account_status = 'ACTIVE' and (
                exists (select 1 from donor_profiles d where d.user_id = u.id and d.published
                        and d.available and not d.moderated_hidden)
                or exists (select 1 from blood_requests r where r.requester_id = u.id
                           and r.status = 'OPEN' and not r.moderated_hidden)
                or exists (select 1 from interactions i where (i.sender_id = :actor and i.receiver_id = u.id)
                           or (i.receiver_id = :actor and i.sender_id = u.id))))
            """;
    private static final String REPORT_COLUMNS = "id, reporter_id, target_type, target_id, reason, status, created_at";

    private final JdbcClient db;
    private final UserRepository users;

    public ModerationService(JdbcClient db, UserRepository users) {
        this.db = db;
        this.users = users;
    }

    @Transactional
    public Report report(long reporter, ReportTargetType type, long target, String reason) {
        DonorProfileService.lockActiveUser(users, reporter);
        String predicate = switch (type) {
            case DONOR_PROFILE -> VISIBLE_DONOR;
            case BLOOD_REQUEST -> VISIBLE_REQUEST;
            case USER -> KNOWN_USER;
        };
        var eligibility = db.sql("select " + predicate).param("target", target);
        if (type == ReportTargetType.USER) eligibility.param("actor", reporter);
        if (!eligibility.query(Boolean.class).single()) throw notFound();

        var generated = new GeneratedKeyHolder();
        db.sql("insert into reports (reporter_id, target_type, target_id, reason) values (:actor, :type, :target, :reason)")
                .param("actor", reporter).param("type", type.name()).param("target", target).param("reason", reason)
                .update(generated, "id");
        Number id = generated.getKey();
        if (id == null) throw new IllegalStateException("MySQL did not return the report ID");
        return report(id.longValue());
    }

    public PageResponse<Report> list(PageQuery query, ReportStatus status) {
        var count = db.sql("select count(*) from reports where (:status is null or status = :status)")
                .param("status", status == null ? null : status.name()).query(Long.class).single();
        var pageable = query.toPageRequest("id");
        var items = db.sql("select " + REPORT_COLUMNS + " from reports where (:status is null or status = :status)"
                        + " order by created_at desc, id desc limit :limit offset :offset")
                .param("status", status == null ? null : status.name()).param("limit", query.size())
                .param("offset", pageable.getOffset()).query(ModerationService::mapReport).list();
        return PageResponse.from(new PageImpl<>(items, pageable, count));
    }

    @Transactional
    public Report resolve(long id, ReportStatus status) {
        int affected = db.sql("update reports set status = :status where id = :id and status = 'PENDING'")
                .param("status", status.name()).param("id", id).update();
        Report result = report(id);
        if (affected == 0) throw new ApiException(409, "INVALID_TRANSITION", "Ce signalement a déjà été traité.");
        return result;
    }

    public Target target(long reportId) {
        Report report = report(reportId);
        return switch (report.targetType()) {
            case DONOR_PROFILE -> db.sql("""
                    select d.user_id, d.blood_type, d.city, d.moderated_hidden, u.account_status
                    from donor_profiles d join users u on u.id = d.user_id where d.user_id = :id
                    """).param("id", report.targetId()).query((rs, index) -> new Target(rs.getLong("user_id"),
                        report.targetType(), null, rs.getString("blood_type"), rs.getString("city"), null,
                        rs.getBoolean("moderated_hidden"), AccountStatus.valueOf(rs.getString("account_status")), null))
                    .optional().orElseThrow(ModerationService::notFound);
            case BLOOD_REQUEST -> db.sql("""
                    select r.id, r.blood_type, r.city, r.status, r.moderated_hidden, u.account_status
                    from blood_requests r join users u on u.id = r.requester_id where r.id = :id
                    """).param("id", report.targetId()).query((rs, index) -> new Target(rs.getLong("id"),
                        report.targetType(), null, rs.getString("blood_type"), rs.getString("city"), rs.getString("status"),
                        rs.getBoolean("moderated_hidden"), AccountStatus.valueOf(rs.getString("account_status")), null))
                    .optional().orElseThrow(ModerationService::notFound);
            case USER -> users.findById(report.targetId()).map(user -> new Target(user.getId(), report.targetType(),
                        user.getDisplayName(), null, null, null, null, user.getAccountStatus(), user.getRole()))
                    .orElseThrow(ModerationService::notFound);
        };
    }

    @Transactional
    public DonorVisibility donorVisibility(long id, boolean hidden) {
        users.lockById(id).orElseThrow(ModerationService::notFound);
        boolean current = db.sql("select moderated_hidden from donor_profiles where user_id = :id for update")
                .param("id", id).query(Boolean.class).optional().orElseThrow(ModerationService::notFound);
        if (current != hidden) {
            db.sql("update donor_profiles set moderated_hidden = :hidden, updated_at = UTC_TIMESTAMP(6) where user_id = :id")
                    .param("hidden", hidden).param("id", id).update();
        }
        return new DonorVisibility(id, hidden);
    }

    @Transactional
    public RequestVisibility requestVisibility(long id, boolean hidden) {
        long owner = db.sql("select requester_id from blood_requests where id = :id").param("id", id)
                .query(Long.class).optional().orElseThrow(ModerationService::notFound);
        users.lockById(owner).orElseThrow(ModerationService::notFound);
        boolean current = db.sql("select moderated_hidden from blood_requests where id = :id for update")
                .param("id", id).query(Boolean.class).optional().orElseThrow(ModerationService::notFound);
        if (current != hidden) {
            db.sql("update blood_requests set moderated_hidden = :hidden, updated_at = UTC_TIMESTAMP(6) where id = :id")
                    .param("hidden", hidden).param("id", id).update();
        }
        return new RequestVisibility(id, hidden);
    }

    @Transactional
    public AccountState accountStatus(long id, AccountStatus status) {
        var user = users.lockById(id).orElseThrow(ModerationService::notFound);
        if (user.getRole() != Role.USER) throw new ApiException(403, "FORBIDDEN", "Accès refusé.");
        if (user.getAccountStatus() != status) {
            db.sql("update users set account_status = :status where id = :id and role = 'USER'")
                    .param("status", status.name()).param("id", id).update();
            if (status == AccountStatus.SUSPENDED) {
                db.sql("""
                        delete from interaction_contact_shares where interaction_id in (
                            select id from interactions where sender_id = :id or receiver_id = :id
                        )
                        """).param("id", id).update();
            }
        }
        return new AccountState(id, status);
    }

    private Report report(long id) {
        return db.sql("select " + REPORT_COLUMNS + " from reports where id = :id").param("id", id)
                .query(ModerationService::mapReport).optional().orElseThrow(ModerationService::notFound);
    }

    private static Report mapReport(ResultSet rs, int index) throws SQLException {
        return new Report(rs.getLong("id"), rs.getLong("reporter_id"),
                ReportTargetType.valueOf(rs.getString("target_type")), rs.getLong("target_id"), rs.getString("reason"),
                ReportStatus.valueOf(rs.getString("status")), rs.getObject("created_at", LocalDateTime.class).toInstant(ZoneOffset.UTC));
    }

    private static ApiException notFound() { return new ApiException(404, "NOT_FOUND", "Ressource introuvable."); }
}
