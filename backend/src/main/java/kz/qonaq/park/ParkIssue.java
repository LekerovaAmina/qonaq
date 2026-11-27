package kz.qonaq.park;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Жалоба туриста: полный мусорный бак, грязный туалет и т.п.
 */
@Entity
@Table(name = "park_issues")
public class ParkIssue {

    public enum Type {
        TRASH, TOILET, OTHER;
    }


    public enum Status {
        NEW, IN_PROGRESS, RESOLVED;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "park_id", nullable = false)
    private UUID parkId;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;
    private String comment;
    @Column(name = "photo_url")
    private String photoUrl;
    private Double lat;
    private Double lng;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.NEW;
    @Column(name = "client_uuid", nullable = false, unique = true)
    private UUID clientUuid;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public UUID getId() {
        return this.id;
    }

    public UUID getParkId() {
        return this.parkId;
    }

    public UUID getUserId() {
        return this.userId;
    }

    public Type getType() {
        return this.type;
    }

    public String getComment() {
        return this.comment;
    }

    public String getPhotoUrl() {
        return this.photoUrl;
    }

    public Double getLat() {
        return this.lat;
    }

    public Double getLng() {
        return this.lng;
    }

    public Status getStatus() {
        return this.status;
    }

    public UUID getClientUuid() {
        return this.clientUuid;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setParkId(final UUID parkId) {
        this.parkId = parkId;
    }

    public void setUserId(final UUID userId) {
        this.userId = userId;
    }

    public void setType(final Type type) {
        this.type = type;
    }

    public void setComment(final String comment) {
        this.comment = comment;
    }

    public void setPhotoUrl(final String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public void setLat(final Double lat) {
        this.lat = lat;
    }

    public void setLng(final Double lng) {
        this.lng = lng;
    }

    public void setStatus(final Status status) {
        this.status = status;
    }

    public void setClientUuid(final UUID clientUuid) {
        this.clientUuid = clientUuid;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }
}
