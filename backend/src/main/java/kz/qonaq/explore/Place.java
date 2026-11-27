package kz.qonaq.explore;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "places")
public class Place {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlaceType type;
    /**
     * Город, к которому место относится (для природы — ближайший крупный город)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id")
    private City city;
    /**
     * Область, например "Алматинская область"
     */
    private String region;
    @Column(name = "name_ru", nullable = false)
    private String nameRu;
    @Column(name = "name_en", nullable = false)
    private String nameEn;
    @Column(name = "name_zh")
    private String nameZh;
    @Column(name = "description_ru")
    private String descriptionRu;
    @Column(name = "description_en")
    private String descriptionEn;
    /**
     * Короткий совет: когда ехать, что взять
     */
    @Column(name = "tip_ru")
    private String tipRu;
    @Column(name = "tip_en")
    private String tipEn;
    @Column(name = "distance_from_city_km")
    private Integer distanceFromCityKm;
    @Column(name = "photo_url")
    private String photoUrl;
    @Column(nullable = false)
    private boolean unesco;
    private double lat;
    private double lng;
    /**
     * Если это нацпарк с индексом загруженности — ссылка на парк
     */
    @Column(name = "park_id")
    private UUID parkId;
    /** Поисковый запрос для фото в Википедии (на русском) */
    @Column(name = "photo_query")
    private String photoQuery;

    public UUID getId() {
        return this.id;
    }

    public PlaceType getType() {
        return this.type;
    }

    /**
     * Город, к которому место относится (для природы — ближайший крупный город)
     */
    public City getCity() {
        return this.city;
    }

    /**
     * Область, например "Алматинская область"
     */
    public String getRegion() {
        return this.region;
    }

    public String getNameRu() {
        return this.nameRu;
    }

    public String getNameEn() {
        return this.nameEn;
    }

    public String getNameZh() {
        return this.nameZh;
    }

    public String getDescriptionRu() {
        return this.descriptionRu;
    }

    public String getDescriptionEn() {
        return this.descriptionEn;
    }

    /**
     * Короткий совет: когда ехать, что взять
     */
    public String getTipRu() {
        return this.tipRu;
    }

    public String getTipEn() {
        return this.tipEn;
    }

    public Integer getDistanceFromCityKm() {
        return this.distanceFromCityKm;
    }

    public String getPhotoUrl() {
        return this.photoUrl;
    }

    public boolean isUnesco() {
        return this.unesco;
    }

    public double getLat() {
        return this.lat;
    }

    public double getLng() {
        return this.lng;
    }

    /**
     * Если это нацпарк с индексом загруженности — ссылка на парк
     */
    public UUID getParkId() {
        return this.parkId;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setType(final PlaceType type) {
        this.type = type;
    }

    /**
     * Город, к которому место относится (для природы — ближайший крупный город)
     */
    public void setCity(final City city) {
        this.city = city;
    }

    /**
     * Область, например "Алматинская область"
     */
    public void setRegion(final String region) {
        this.region = region;
    }

    public void setNameRu(final String nameRu) {
        this.nameRu = nameRu;
    }

    public void setNameEn(final String nameEn) {
        this.nameEn = nameEn;
    }

    public void setNameZh(final String nameZh) {
        this.nameZh = nameZh;
    }

    public void setDescriptionRu(final String descriptionRu) {
        this.descriptionRu = descriptionRu;
    }

    public void setDescriptionEn(final String descriptionEn) {
        this.descriptionEn = descriptionEn;
    }

    /**
     * Короткий совет: когда ехать, что взять
     */
    public void setTipRu(final String tipRu) {
        this.tipRu = tipRu;
    }

    public void setTipEn(final String tipEn) {
        this.tipEn = tipEn;
    }

    public void setDistanceFromCityKm(final Integer distanceFromCityKm) {
        this.distanceFromCityKm = distanceFromCityKm;
    }

    public void setPhotoUrl(final String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public void setUnesco(final boolean unesco) {
        this.unesco = unesco;
    }

    public void setLat(final double lat) {
        this.lat = lat;
    }

    public void setLng(final double lng) {
        this.lng = lng;
    }

    /**
     * Если это нацпарк с индексом загруженности — ссылка на парк
     */
    public void setParkId(final UUID parkId) {
        this.parkId = parkId;
    }

    public String getPhotoQuery() {
        return this.photoQuery;
    }

    public void setPhotoQuery(final String photoQuery) {
        this.photoQuery = photoQuery;
    }
}
