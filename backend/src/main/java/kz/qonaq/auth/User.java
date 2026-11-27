package kz.qonaq.auth;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true)
    private String email;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;
    @Column(name = "full_name", nullable = false)
    private String fullName;
    /**
     * Язык интерфейса и перевода чата: en, zh, ru, kk
     */
    @Column(nullable = false)
    private String language = "en";
    private String phone;
    private String city;
    private String bio;
    @Column(name = "avatar_url")
    private String avatarUrl;
    /**
     * Для хозяев и гидов: проверен ли админом
     */
    @Column(nullable = false)
    private boolean verified;
    @Column(nullable = false)
    private boolean blocked;
    @Column(name = "blocked_reason")
    private String blockedReason;
    @Column(name = "payout_details")
    private String payoutDetails;
    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;
    @Column(name = "push_token")
    private String pushToken;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() {
        return this.id;
    }

    public String getEmail() {
        return this.email;
    }

    public String getPasswordHash() {
        return this.passwordHash;
    }

    public Role getRole() {
        return this.role;
    }

    public String getFullName() {
        return this.fullName;
    }

    /**
     * Язык интерфейса и перевода чата: en, zh, ru, kk
     */
    public String getLanguage() {
        return this.language;
    }

    public String getPhone() {
        return this.phone;
    }

    public String getCity() {
        return this.city;
    }

    public String getBio() {
        return this.bio;
    }

    public String getAvatarUrl() {
        return this.avatarUrl;
    }

    /**
     * Для хозяев и гидов: проверен ли админом
     */
    public boolean isVerified() {
        return this.verified;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setEmail(final String email) {
        this.email = email;
    }

    public void setPasswordHash(final String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setRole(final Role role) {
        this.role = role;
    }

    public void setFullName(final String fullName) {
        this.fullName = fullName;
    }

    /**
     * Язык интерфейса и перевода чата: en, zh, ru, kk
     */
    public void setLanguage(final String language) {
        this.language = language;
    }

    public void setPhone(final String phone) {
        this.phone = phone;
    }

    public void setCity(final String city) {
        this.city = city;
    }

    public void setBio(final String bio) {
        this.bio = bio;
    }

    public void setAvatarUrl(final String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    /**
     * Для хозяев и гидов: проверен ли админом
     */
    public void setVerified(final boolean verified) {
        this.verified = verified;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isBlocked() { return blocked; }
    public void setBlocked(boolean blocked) { this.blocked = blocked; }
    public String getBlockedReason() { return blockedReason; }
    public void setBlockedReason(String blockedReason) { this.blockedReason = blockedReason; }
    public String getPayoutDetails() { return payoutDetails; }
    public void setPayoutDetails(String payoutDetails) { this.payoutDetails = payoutDetails; }
    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean v) { this.emailVerified = v; }
    public String getPushToken() { return pushToken; }
    public void setPushToken(String t) { this.pushToken = t; }
}
