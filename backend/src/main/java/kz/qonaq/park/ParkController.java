package kz.qonaq.park;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kz.qonaq.auth.UserPrincipal;
import kz.qonaq.common.ApiException;
import kz.qonaq.common.Lang;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ParkController {
    private final ParkRepository parks;
    private final ParkCheckinRepository checkins;
    private final ParkIssueRepository issues;
    private final ParkLoadService loadService;


    public record ParkDto(UUID id, String name, double lat, double lng, int comfortCapacity, int loadIndex, String level, Instant updatedAt) {
    }


    public record LoadDto(UUID parkId, String name, int loadIndex, String level, Double trafficFactor, long bookingsCount, long checkinsCount, Instant updatedAt, boolean trafficFromTwoGis, List<ParkLoadService.DayForecast> forecast) {
    }


    /**
     * clientUuid генерирует телефон — офлайн-очередь может отправить одно действие дважды
     */
    public record CheckinRequest(@NotNull UUID clientUuid, Instant checkedInAt) {
    }


    public record IssueRequest(@NotNull UUID clientUuid, @NotNull ParkIssue.Type type, String comment, String photoUrl, Double lat, Double lng, Instant createdAt) {
    }


    public record IssueDto(UUID id, UUID parkId, ParkIssue.Type type, String comment, String photoUrl, Double lat, Double lng, ParkIssue.Status status, Instant createdAt) {
        static IssueDto from(ParkIssue i) {
            return new IssueDto(i.getId(), i.getParkId(), i.getType(), i.getComment(), i.getPhotoUrl(), i.getLat(), i.getLng(), i.getStatus(), i.getCreatedAt());
        }
    }


    public record IssueStatusRequest(@NotNull ParkIssue.Status status) {
    }

    @GetMapping("/parks")
    public List<ParkDto> list(@RequestParam(defaultValue = "en") String lang) {
        return parks.findAll().stream().map(p -> {
            ParkLoadSnapshot s = loadService.latestOrCalculate(p);
            return new ParkDto(p.getId(), Lang.pick(lang, p.getNameRu(), p.getNameEn()), p.getLat(), p.getLng(), p.getComfortCapacity(), s.getLoadIndex(), ParkLoadService.level(s.getLoadIndex()), s.getCalculatedAt());
        }).toList();
    }

    @GetMapping("/parks/{id}/load")
    public LoadDto load(@PathVariable UUID id, @RequestParam(defaultValue = "en") String lang) {
        Park p = parks.findById(id).orElseThrow(() -> ApiException.notFound("Парк"));
        ParkLoadSnapshot s = loadService.latestOrCalculate(p);
        return new LoadDto(p.getId(), Lang.pick(lang, p.getNameRu(), p.getNameEn()), s.getLoadIndex(), ParkLoadService.level(s.getLoadIndex()), s.getTrafficFactor(), s.getBookingsCount(), s.getCheckinsCount(), s.getCalculatedAt(), s.getTrafficFactor() != null, loadService.forecast(p));
    }

    @PostMapping("/parks/{id}/checkins")
    @Transactional
    public void checkin(@PathVariable UUID id, @Valid @RequestBody CheckinRequest req) {
        if (!parks.existsById(id)) throw ApiException.notFound("Парк");
        if (checkins.existsByClientUuid(req.clientUuid())) return; // уже приняли этот чек-ин
        ParkCheckin c = new ParkCheckin();
        c.setParkId(id);
        c.setUserId(UserPrincipal.current().id());
        c.setClientUuid(req.clientUuid());
        c.setCheckedInAt(req.checkedInAt() == null ? Instant.now() : req.checkedInAt());
        checkins.save(c);
    }

    @PostMapping("/parks/{id}/issues")
    @Transactional
    public IssueDto report(@PathVariable UUID id, @Valid @RequestBody IssueRequest req) {
        if (!parks.existsById(id)) throw ApiException.notFound("Парк");
        var existing = issues.findByClientUuid(req.clientUuid());
        if (existing.isPresent()) return IssueDto.from(existing.get());
        ParkIssue i = new ParkIssue();
        i.setParkId(id);
        i.setUserId(UserPrincipal.current().id());
        i.setClientUuid(req.clientUuid());
        i.setType(req.type());
        i.setComment(req.comment());
        i.setPhotoUrl(req.photoUrl());
        i.setLat(req.lat());
        i.setLng(req.lng());
        i.setCreatedAt(req.createdAt() == null ? Instant.now() : req.createdAt());
        return IssueDto.from(issues.save(i));
    }

    @GetMapping("/parks/{id}/issues")
    public List<IssueDto> parkIssues(@PathVariable UUID id) {
        return issues.findByParkIdOrderByCreatedAtDesc(id).stream().map(IssueDto::from).toList();
    }

    @GetMapping("/admin/issues")
    public List<IssueDto> openIssues() {
        return issues.findByStatusNotOrderByCreatedAtDesc(ParkIssue.Status.RESOLVED).stream().map(IssueDto::from).toList();
    }

    @PatchMapping("/admin/issues/{issueId}")
    @Transactional
    public IssueDto setStatus(@PathVariable UUID issueId, @Valid @RequestBody IssueStatusRequest req) {
        ParkIssue i = issues.findById(issueId).orElseThrow(() -> ApiException.notFound("Жалоба"));
        i.setStatus(req.status());
        return IssueDto.from(i);
    }

    public ParkController(final ParkRepository parks, final ParkCheckinRepository checkins, final ParkIssueRepository issues, final ParkLoadService loadService) {
        this.parks = parks;
        this.checkins = checkins;
        this.issues = issues;
        this.loadService = loadService;
    }
}
