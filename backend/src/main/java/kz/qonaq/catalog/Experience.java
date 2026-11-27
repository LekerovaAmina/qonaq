package kz.qonaq.catalog;

import jakarta.persistence.*;
import kz.qonaq.auth.User;
import java.time.Instant;
import java.util.UUID;

/**
 * Ужин у семьи, мастер-класс или тур гида. Бронируется одинаково через слоты.
 */
@Entity
@Table(name = "experiences")
public class Experience {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private User owner;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExperienceType type;
    @Column(nullable = false)
    private String title;
    @Column(name = "title_en")
    private String titleEn;
    private String description;
    @Column(name = "description_en")
    private String descriptionEn;
    @Column(nullable = false)
    private String city;
    /**
     * Точные координаты. До оплаты отдаём только округлённые (район).
     */
    private double lat;
    private double lng;
    /**
     * Точный адрес / точка сбора — показывается только после оплаты
     */
    @Column(name = "meeting_point")
    private String meetingPoint;
    @Column(name = "price_per_guest_tiyn", nullable = false)
    private long pricePerGuestTiyn;
    @Column(name = "max_guests", nullable = false)
    private int maxGuests;
    @Column(name = "duration_min", nullable = false)
    private int durationMin;
    /**
     * Языки хозяина через запятую: "ru,kk,en"
     */
    private String languages;
    /**
     * Что включено: меню, транспорт и т.п.
     */
    private String includes;
    @Column(name = "photo_url")
    private String photoUrl;
    /**
     * Для туров в нацпарк
     */
    @Column(name = "park_id")
    private UUID parkId;
    @Column(name = "is_published", nullable = false)
    private boolean published = true;
    @Column(name = "rating_avg")
    private Double ratingAvg;
    @Column(name = "rating_count", nullable = false)
    private int ratingCount;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() {
        return this.id;
    }

    public User getOwner() {
        return this.owner;
    }

    public ExperienceType getType() {
        return this.type;
    }

    public String getTitle() {
        return this.title;
    }

    public String getTitleEn() {
        return this.titleEn;
    }

    public String getDescription() {
        return this.description;
    }

    public String getDescriptionEn() {
        return this.descriptionEn;
    }

    public String getCity() {
        return this.city;
    }

    /**
     * Точные координаты. До оплаты отдаём только округлённые (район).
     */
    public double getLat() {
        return this.lat;
    }

    public double getLng() {
        return this.lng;
    }

    /**
     * Точный адрес / точка сбора — показывается только после оплаты
     */
    public String getMeetingPoint() {
        return this.meetingPoint;
    }

    public long getPricePerGuestTiyn() {
        return this.pricePerGuestTiyn;
    }

    public int getMaxGuests() {
        return this.maxGuests;
    }

    public int getDurationMin() {
        return this.durationMin;
    }

    /**
     * Языки хозяина через запятую: "ru,kk,en"
     */
    public String getLanguages() {
        return this.languages;
    }

    /**
     * Что включено: меню, транспорт и т.п.
     */
    public String getIncludes() {
        return this.includes;
    }

    public String getPhotoUrl() {
        return this.photoUrl;
    }

    /**
     * Для туров в нацпарк
     */
    public UUID getParkId() {
        return this.parkId;
    }

    public boolean isPublished() {
        return this.published;
    }

    public Double getRatingAvg() {
        return this.ratingAvg;
    }

    public int getRatingCount() {
        return this.ratingCount;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setOwner(final User owner) {
        this.owner = owner;
    }

    public void setType(final ExperienceType type) {
        this.type = type;
    }

    public void setTitle(final String title) {
        this.title = title;
    }

    public void setTitleEn(final String titleEn) {
        this.titleEn = titleEn;
    }

    public void setDescription(final String description) {
        this.description = description;
    }

    public void setDescriptionEn(final String descriptionEn) {
        this.descriptionEn = descriptionEn;
    }

    public void setCity(final String city) {
        this.city = city;
    }

    /**
     * Точные координаты. До оплаты отдаём только округлённые (район).
     */
    public void setLat(final double lat) {
        this.lat = lat;
    }

    public void setLng(final double lng) {
        this.lng = lng;
    }

    /**
     * Точный адрес / точка сбора — показывается только после оплаты
     */
    public void setMeetingPoint(final String meetingPoint) {
        this.meetingPoint = meetingPoint;
    }

    public void setPricePerGuestTiyn(final long pricePerGuestTiyn) {
        this.pricePerGuestTiyn = pricePerGuestTiyn;
    }

    public void setMaxGuests(final int maxGuests) {
        this.maxGuests = maxGuests;
    }

    public void setDurationMin(final int durationMin) {
        this.durationMin = durationMin;
    }

    /**
     * Языки хозяина через запятую: "ru,kk,en"
     */
    public void setLanguages(final String languages) {
        this.languages = languages;
    }

    /**
     * Что включено: меню, транспорт и т.п.
     */
    public void setIncludes(final String includes) {
        this.includes = includes;
    }

    public void setPhotoUrl(final String photoUrl) {
        this.photoUrl = photoUrl;
    }

    /**
     * Для туров в нацпарк
     */
    public void setParkId(final UUID parkId) {
        this.parkId = parkId;
    }

    public void setPublished(final boolean published) {
        this.published = published;
    }

    public void setRatingAvg(final Double ratingAvg) {
        this.ratingAvg = ratingAvg;
    }

    public void setRatingCount(final int ratingCount) {
        this.ratingCount = ratingCount;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }
}
