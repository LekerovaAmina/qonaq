package kz.qonaq.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import kz.qonaq.auth.Role;
import kz.qonaq.auth.User;
import kz.qonaq.auth.UserPrincipal;
import kz.qonaq.auth.UserRepository;
import kz.qonaq.common.ApiException;
import kz.qonaq.common.Lang;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final ExperienceRepository experiences;
    private final SlotRepository slots;
    private final TourStopRepository stops;
    private final UserRepository users;


    public record HostDto(UUID id, String fullName, String avatarUrl, String bio, boolean verified) {
    }


    /**
     * Карточка в ленте. Координаты округлены до ~1 км: точный адрес только после оплаты.
     */
    public record ExperienceCard(UUID id, ExperienceType type, String title, String city, double approxLat, double approxLng, long pricePerGuestTiyn, int maxGuests, int durationMin, String languages, String photoUrl, UUID parkId, Double ratingAvg, int ratingCount, HostDto host) {
    }


    public record SlotDto(UUID id, Instant startsAt, int seatsTotal, int seatsLeft) {
        static SlotDto from(Slot s) {
            return new SlotDto(s.getId(), s.getStartsAt(), s.getSeatsTotal(), s.getSeatsLeft());
        }
    }


    public record StopDto(int orderNo, String title, double lat, double lng, UUID placeId, UUID linkedExperienceId) {
    }


    public record ExperienceDetail(ExperienceCard card, String description, String includes, List<SlotDto> slots, List<StopDto> route) {
    }


    public record CreateExperienceRequest(@NotNull ExperienceType type, @NotBlank String title, String titleEn, String description, String descriptionEn, @NotBlank String city, double lat, double lng, String meetingPoint, @Positive long pricePerGuestTiyn, @Min(1) @Max(30) int maxGuests, @Min(30) int durationMin, String languages, String includes, String photoUrl, UUID parkId, List<CreateStop> route) {
    }


    public record CreateStop(@NotBlank String title, String titleEn, double lat, double lng, UUID placeId, UUID linkedExperienceId) {
    }


    public record CreateSlotRequest(@NotNull @Future Instant startsAt, @Min(1) int seats) {
    }

    // ---------- Публичное ----------
    /**
     * Лента. type=HOME_DINNER|MASTERCLASS|TOUR, city, parkId — все необязательные
     */
    @GetMapping("/experiences")
    @Transactional(readOnly = true)
    public List<ExperienceCard> list(@RequestParam(required = false) ExperienceType type, @RequestParam(required = false) String city, @RequestParam(required = false) UUID parkId, @RequestParam(defaultValue = "en") String lang) {
        String cityFilter = city == null ? "" : city.toLowerCase();
        return experiences.search(type, cityFilter, parkId).stream().filter(e -> !e.getOwner().isBlocked()).map(e -> card(e, lang)).toList();
    }

    @GetMapping("/experiences/{id}")
    @Transactional(readOnly = true)
    public ExperienceDetail detail(@PathVariable UUID id, @RequestParam(defaultValue = "en") String lang) {
        Experience e = experiences.findById(id).filter(x -> !x.getOwner().isBlocked()).orElseThrow(() -> ApiException.notFound("Впечатление"));
        List<SlotDto> s = slots.findByExperienceIdAndStartsAtAfterOrderByStartsAtAsc(id, Instant.now()).stream().map(SlotDto::from).toList();
        return new ExperienceDetail(card(e, lang), Lang.pick(lang, e.getDescription(), e.getDescriptionEn()), e.getIncludes(), s, route(id, lang));
    }

    // ---------- Хозяин / гид ----------
    @PostMapping("/experiences")
    @Transactional
    public ExperienceDetail create(@Valid @RequestBody CreateExperienceRequest req) {
        User owner = currentHost();
        if (req.type() == ExperienceType.TOUR && owner.getRole() != Role.GUIDE) {
            throw ApiException.badRequest("ONLY_GUIDE_TOURS", "Туры создают только гиды");
        }
        Experience e = new Experience();
        e.setOwner(owner);
        e.setType(req.type());
        e.setTitle(req.title());
        e.setTitleEn(req.titleEn());
        e.setDescription(req.description());
        e.setDescriptionEn(req.descriptionEn());
        e.setCity(req.city());
        e.setLat(req.lat());
        e.setLng(req.lng());
        e.setMeetingPoint(req.meetingPoint());
        e.setPricePerGuestTiyn(req.pricePerGuestTiyn());
        e.setMaxGuests(req.maxGuests());
        e.setDurationMin(req.durationMin());
        e.setLanguages(req.languages());
        e.setIncludes(req.includes());
        e.setPhotoUrl(req.photoUrl());
        e.setParkId(req.parkId());
        experiences.save(e);
        if (req.route() != null) {
            int i = 1;
            for (CreateStop cs : req.route()) {
                TourStop st = new TourStop();
                st.setExperienceId(e.getId());
                st.setOrderNo(i++);
                st.setTitle(cs.title());
                st.setTitleEn(cs.titleEn());
                st.setLat(cs.lat());
                st.setLng(cs.lng());
                st.setPlaceId(cs.placeId());
                st.setLinkedExperienceId(cs.linkedExperienceId());
                stops.save(st);
            }
        }
        return new ExperienceDetail(card(e, "ru"), e.getDescription(), e.getIncludes(), List.of(), route(e.getId(), "ru"));
    }

    @PostMapping("/experiences/{id}/slots")
    @Transactional
    public SlotDto addSlot(@PathVariable UUID id, @Valid @RequestBody CreateSlotRequest req) {
        Experience e = experiences.findById(id).orElseThrow(() -> ApiException.notFound("Впечатление"));
        if (!e.getOwner().getId().equals(UserPrincipal.current().id())) throw ApiException.forbidden();
        if (req.seats() > e.getMaxGuests()) {
            throw ApiException.badRequest("TOO_MANY_SEATS", "Мест больше, чем максимум гостей");
        }
        Slot s = new Slot();
        s.setExperience(e);
        s.setStartsAt(req.startsAt());
        s.setSeatsTotal(req.seats());
        s.setSeatsLeft(req.seats());
        return SlotDto.from(slots.save(s));
    }

    /** Редактирование анкеты — только пока нет активных броней (иначе договариваются в чате). */
    @PutMapping("/experiences/{id}")
    @Transactional
    public ExperienceDetail update(@PathVariable UUID id, @Valid @RequestBody CreateExperienceRequest req) {
        User owner = currentHost();
        Experience e = experiences.findById(id).orElseThrow(() -> ApiException.notFound("Впечатление"));
        if (!e.getOwner().getId().equals(owner.getId())) throw ApiException.forbidden();
        Integer active = jdbc.queryForObject("select count(*) from bookings b join slots s on s.id = b.slot_id where s.experience_id = ? and b.status in ('PENDING','CONFIRMED')", Integer.class, id);
        if (active != null && active > 0)
            throw ApiException.conflict("HAS_BOOKINGS", "Анкету уже забронировали — изменения обсудите с гостями в чате");
        e.setTitle(req.title());
        e.setTitleEn(req.titleEn());
        e.setDescription(req.description());
        e.setDescriptionEn(req.descriptionEn());
        e.setCity(req.city());
        e.setLat(req.lat());
        e.setLng(req.lng());
        e.setMeetingPoint(req.meetingPoint());
        e.setPricePerGuestTiyn(req.pricePerGuestTiyn());
        e.setMaxGuests(req.maxGuests());
        e.setDurationMin(req.durationMin());
        e.setLanguages(req.languages());
        e.setIncludes(req.includes());
        if (req.photoUrl() != null) e.setPhotoUrl(req.photoUrl());
        List<SlotDto> s = slots.findByExperienceIdAndStartsAtAfterOrderByStartsAtAsc(id, Instant.now()).stream().map(SlotDto::from).toList();
        return new ExperienceDetail(card(e, "ru"), e.getDescription(), e.getIncludes(), s, route(id, "ru"));
    }

    /** Удалить дату, если на неё никто не записан */
    @DeleteMapping("/experiences/{id}/slots/{slotId}")
    @Transactional
    public void deleteSlot(@PathVariable UUID id, @PathVariable UUID slotId) {
        Experience e = experiences.findById(id).orElseThrow(() -> ApiException.notFound("Впечатление"));
        if (!e.getOwner().getId().equals(UserPrincipal.current().id())) throw ApiException.forbidden();
        Slot s = slots.findById(slotId).filter(x -> x.getExperience().getId().equals(id)).orElseThrow(() -> ApiException.notFound("Дата"));
        Integer any = jdbc.queryForObject("select count(*) from bookings where slot_id = ? and status in ('PENDING','CONFIRMED','COMPLETED')", Integer.class, slotId);
        if (any != null && any > 0) throw ApiException.conflict("HAS_BOOKINGS", "На эту дату уже есть брони");
        slots.delete(s);
    }

    @GetMapping("/experiences/my")
    @Transactional(readOnly = true)
    public List<ExperienceCard> my(@RequestParam(defaultValue = "ru") String lang) {
        return experiences.findByOwnerId(UserPrincipal.current().id()).stream().map(e -> card(e, lang)).toList();
    }

    // ---------- helpers ----------
    private User currentHost() {
        UserPrincipal p = UserPrincipal.current();
        if (p.role() != Role.HOST && p.role() != Role.GUIDE) throw ApiException.forbidden();
        User u = users.findById(p.id()).orElseThrow(() -> ApiException.notFound("Пользователь"));
        if (u.isBlocked()) {
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "BLOCKED", "Аккаунт заблокирован модератором: " + (u.getBlockedReason() == null ? "много жалоб" : u.getBlockedReason()));
        }
        if (!u.isEmailVerified()) {
            throw ApiException.badRequest("EMAIL_NOT_VERIFIED", "Подтвердите почту — мы отправили код на email");
        }
        if (!u.isVerified()) {
            throw ApiException.badRequest("NOT_VERIFIED", "Профиль ещё не проверен администратором");
        }
        return u;
    }

    private List<StopDto> route(UUID experienceId, String lang) {
        return stops.findByExperienceIdOrderByOrderNoAsc(experienceId).stream().map(st -> new StopDto(st.getOrderNo(), Lang.pick(lang, st.getTitle(), st.getTitleEn()), st.getLat(), st.getLng(), st.getPlaceId(), st.getLinkedExperienceId())).toList();
    }

    static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    static ExperienceCard card(Experience e, String lang) {
        User o = e.getOwner();
        return new ExperienceCard(e.getId(), e.getType(), Lang.pick(lang, e.getTitle(), e.getTitleEn()), e.getCity(), round2(e.getLat()), round2(e.getLng()), e.getPricePerGuestTiyn(), e.getMaxGuests(), e.getDurationMin(), e.getLanguages(), e.getPhotoUrl(), e.getParkId(), e.getRatingAvg(), e.getRatingCount(), new HostDto(o.getId(), o.getFullName(), o.getAvatarUrl(), o.getBio(), o.isVerified()));
    }

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    public CatalogController(final ExperienceRepository experiences, final SlotRepository slots, final TourStopRepository stops, final UserRepository users) {
        this.experiences = experiences;
        this.slots = slots;
        this.stops = stops;
        this.users = users;
    }
}
