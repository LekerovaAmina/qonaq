package kz.qonaq.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import kz.qonaq.auth.Role;
import kz.qonaq.auth.User;
import kz.qonaq.auth.UserPrincipal;
import kz.qonaq.auth.UserRepository;
import kz.qonaq.common.ApiException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Жалобы туристов на хозяев/гидов и модерация в админке.
 * Заблокированный хозяин не может создавать анкеты и даты, его ужины скрыты из ленты.
 */
@RestController
@RequestMapping("/api/v1")
public class ModerationController {
    /** Сколько жалоб подсвечиваем красным в админке */
    static final int ALERT_REPORTS = 3;

    private final JdbcTemplate jdbc;
    private final UserRepository users;

    public ModerationController(JdbcTemplate jdbc, UserRepository users) {
        this.jdbc = jdbc;
        this.users = users;
    }

    public record ReportRequest(@NotNull UUID hostId, UUID experienceId,
                                @NotBlank @Pattern(regexp = "RUDE|NOT_AS_DESCRIBED|NO_SHOW|UNSAFE|OTHER") String reason, String comment) {}

    /** Турист жалуется на хозяина (один раз на одно впечатление). */
    @PostMapping("/reports")
    public void report(@Valid @RequestBody ReportRequest r) {
        UUID me = UserPrincipal.current().id();
        if (me.equals(r.hostId())) throw ApiException.badRequest("SELF_REPORT", "Нельзя пожаловаться на себя");
        User host = users.findById(r.hostId()).orElseThrow(() -> ApiException.notFound("Хозяин"));
        if (host.getRole() != Role.HOST && host.getRole() != Role.GUIDE) throw ApiException.badRequest("NOT_HOST", "Это не хозяин и не гид");
        jdbc.update("insert into host_reports(host_id, reporter_id, experience_id, reason, comment) values (?,?,?,?,?) on conflict do nothing",
                r.hostId(), me, r.experienceId(), r.reason(), r.comment());
    }

    public record HostRow(UUID id, String fullName, String email, String role, String city, boolean verified, boolean blocked,
                          String blockedReason, int reports, int experiences, String payoutDetails, boolean alert) {}

    /** Админ: все хозяева и гиды, сначала с большим числом жалоб. */
    @GetMapping("/admin/hosts")
    public List<HostRow> hosts() {
        return jdbc.query("""
                select u.id, u.full_name, u.email, u.role, u.city, u.verified, u.blocked, u.blocked_reason, u.payout_details,
                       (select count(*) from host_reports r where r.host_id = u.id) as reports,
                       (select count(*) from experiences e where e.owner_id = u.id) as exps
                from users u where u.role in ('HOST','GUIDE')
                order by reports desc, u.verified asc, u.full_name""",
                (rs, i) -> new HostRow(rs.getObject("id", UUID.class), rs.getString("full_name"), rs.getString("email"), rs.getString("role"),
                        rs.getString("city"), rs.getBoolean("verified"), rs.getBoolean("blocked"), rs.getString("blocked_reason"),
                        rs.getInt("reports"), rs.getInt("exps"), rs.getString("payout_details"), rs.getInt("reports") >= ALERT_REPORTS));
    }

    public record ReportRow(UUID id, UUID hostId, String hostName, String reporterName, String experienceTitle, String reason, String comment, Instant createdAt) {}

    @GetMapping("/admin/reports")
    public List<ReportRow> reports() {
        return jdbc.query("""
                select r.id, r.host_id, h.full_name as host_name, t.full_name as reporter_name, e.title, r.reason, r.comment, r.created_at
                from host_reports r join users h on h.id = r.host_id join users t on t.id = r.reporter_id
                left join experiences e on e.id = r.experience_id order by r.created_at desc limit 100""",
                (rs, i) -> new ReportRow(rs.getObject("id", UUID.class), rs.getObject("host_id", UUID.class), rs.getString("host_name"),
                        rs.getString("reporter_name"), rs.getString("title"), rs.getString("reason"), rs.getString("comment"),
                        rs.getTimestamp("created_at").toInstant()));
    }

    public record BlockRequest(String reason) {}

    @PostMapping("/admin/users/{id}/block")
    @Transactional
    public void block(@PathVariable UUID id, @RequestBody(required = false) BlockRequest req) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("Пользователь"));
        if (u.getRole() == Role.ADMIN) throw ApiException.badRequest("ADMIN", "Нельзя заблокировать админа");
        u.setBlocked(true);
        u.setBlockedReason(req == null || req.reason() == null || req.reason().isBlank() ? "много жалоб от туристов" : req.reason());
    }

    // ---------- Отзывы ----------
    public record ReviewRow(UUID id, String experienceTitle, String authorName, int rating, String text, boolean hidden, Instant createdAt) {}

    @GetMapping("/admin/reviews")
    public List<ReviewRow> reviews() {
        return jdbc.query("""
                select r.id, e.title, u.full_name, r.rating, r.text, r.hidden, r.created_at
                from reviews r join experiences e on e.id = r.experience_id join users u on u.id = r.author_id
                where r.author_id <> r.target_user_id order by r.created_at desc limit 200""",
                (rs, i) -> new ReviewRow(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getString(5), rs.getBoolean(6), rs.getTimestamp(7).toInstant()));
    }

    /** Скрыть/вернуть отзыв (оскорбления, спам). Рейтинг анкеты пересчитывается без скрытых. */
    @PostMapping("/admin/reviews/{id}/{action:hide|unhide}")
    @Transactional
    public void hideReview(@PathVariable UUID id, @PathVariable String action) {
        int n = jdbc.update("update reviews set hidden = ? where id = ?", action.equals("hide"), id);
        if (n == 0) throw ApiException.notFound("Отзыв");
        jdbc.update("""
                update experiences e set
                  rating_count = (select count(*) from reviews r where r.experience_id = e.id and not r.hidden and r.target_user_id = e.owner_id),
                  rating_avg = (select round(avg(r.rating)::numeric, 1) from reviews r where r.experience_id = e.id and not r.hidden and r.target_user_id = e.owner_id)
                where e.id = (select experience_id from reviews where id = ?)""", id);
    }

    // ---------- Статистика для акимата / управления туризма ----------
    @GetMapping("/admin/stats")
    public java.util.Map<String, Object> stats() {
        java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("tourists", jdbc.queryForObject("select count(*) from users where role = 'TOURIST'", Integer.class));
        m.put("hosts", jdbc.queryForObject("select count(*) from users where role in ('HOST','GUIDE') and verified and not blocked", Integer.class));
        m.put("bookings", jdbc.queryForObject("select count(*) from bookings where status in ('CONFIRMED','COMPLETED')", Integer.class));
        m.put("guests", jdbc.queryForObject("select coalesce(sum(guests),0) from bookings where status in ('CONFIRMED','COMPLETED')", Integer.class));
        m.put("gmvTiyn", jdbc.queryForObject("select coalesce(sum(amount_tiyn),0) from bookings where status in ('CONFIRMED','COMPLETED')", Long.class));
        m.put("touristsByLanguage", jdbc.queryForList("select language as key, count(*) as value from users where role = 'TOURIST' group by language order by 2 desc"));
        m.put("guestsByCity", jdbc.queryForList("""
                select e.city as key, coalesce(sum(b.guests),0) as value from bookings b join slots s on s.id = b.slot_id
                join experiences e on e.id = s.experience_id where b.status in ('CONFIRMED','COMPLETED') group by e.city order by 2 desc"""));
        m.put("parks", jdbc.queryForList("""
                select p.name_ru as name,
                  (select load_index from park_load_snapshots s where s.park_id = p.id order by calculated_at desc limit 1) as "loadNow",
                  (select round(avg(load_index)) from park_load_snapshots s where s.park_id = p.id and calculated_at > now() - interval '7 days') as "loadAvg7d",
                  (select count(*) from park_checkins c where c.park_id = p.id and c.checked_in_at > now() - interval '30 days') as "checkins30d",
                  (select count(*) from park_issues i where i.park_id = p.id and i.status <> 'RESOLVED') as "issuesOpen",
                  (select count(*) from park_issues i where i.park_id = p.id and i.type = 'TRASH') as "trash",
                  (select count(*) from park_issues i where i.park_id = p.id and i.type = 'TOILET') as "toilet"
                from parks p order by p.name_ru"""));
        return m;
    }

    @PostMapping("/admin/users/{id}/unblock")
    @Transactional
    public void unblock(@PathVariable UUID id) {
        User u = users.findById(id).orElseThrow(() -> ApiException.notFound("Пользователь"));
        u.setBlocked(false);
        u.setBlockedReason(null);
    }
}
