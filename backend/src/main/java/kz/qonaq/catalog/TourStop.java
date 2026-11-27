package kz.qonaq.catalog;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * Точка маршрута тура. Может ссылаться на ужин у семьи (linkedExperienceId).
 */
@Entity
@Table(name = "tour_stops")
public class TourStop {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "experience_id", nullable = false)
    private UUID experienceId;
    @Column(name = "order_no", nullable = false)
    private int orderNo;
    @Column(nullable = false)
    private String title;
    @Column(name = "title_en")
    private String titleEn;
    private double lat;
    private double lng;
    @Column(name = "place_id")
    private UUID placeId;
    @Column(name = "linked_experience_id")
    private UUID linkedExperienceId;

    public UUID getId() {
        return this.id;
    }

    public UUID getExperienceId() {
        return this.experienceId;
    }

    public int getOrderNo() {
        return this.orderNo;
    }

    public String getTitle() {
        return this.title;
    }

    public String getTitleEn() {
        return this.titleEn;
    }

    public double getLat() {
        return this.lat;
    }

    public double getLng() {
        return this.lng;
    }

    public UUID getPlaceId() {
        return this.placeId;
    }

    public UUID getLinkedExperienceId() {
        return this.linkedExperienceId;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setExperienceId(final UUID experienceId) {
        this.experienceId = experienceId;
    }

    public void setOrderNo(final int orderNo) {
        this.orderNo = orderNo;
    }

    public void setTitle(final String title) {
        this.title = title;
    }

    public void setTitleEn(final String titleEn) {
        this.titleEn = titleEn;
    }

    public void setLat(final double lat) {
        this.lat = lat;
    }

    public void setLng(final double lng) {
        this.lng = lng;
    }

    public void setPlaceId(final UUID placeId) {
        this.placeId = placeId;
    }

    public void setLinkedExperienceId(final UUID linkedExperienceId) {
        this.linkedExperienceId = linkedExperienceId;
    }
}
