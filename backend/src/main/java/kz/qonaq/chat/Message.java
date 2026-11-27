package kz.qonaq.chat;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "messages")
public class Message {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "booking_id", nullable = false)
    private UUID bookingId;
    @Column(name = "sender_id", nullable = false)
    private UUID senderId;
    @Column(name = "text_original", nullable = false)
    private String textOriginal;
    @Column(name = "lang_original", nullable = false)
    private String langOriginal;
    @Column(name = "text_translated")
    private String textTranslated;
    @Column(name = "lang_translated")
    private String langTranslated;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() {
        return this.id;
    }

    public UUID getBookingId() {
        return this.bookingId;
    }

    public UUID getSenderId() {
        return this.senderId;
    }

    public String getTextOriginal() {
        return this.textOriginal;
    }

    public String getLangOriginal() {
        return this.langOriginal;
    }

    public String getTextTranslated() {
        return this.textTranslated;
    }

    public String getLangTranslated() {
        return this.langTranslated;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setBookingId(final UUID bookingId) {
        this.bookingId = bookingId;
    }

    public void setSenderId(final UUID senderId) {
        this.senderId = senderId;
    }

    public void setTextOriginal(final String textOriginal) {
        this.textOriginal = textOriginal;
    }

    public void setLangOriginal(final String langOriginal) {
        this.langOriginal = langOriginal;
    }

    public void setTextTranslated(final String textTranslated) {
        this.textTranslated = textTranslated;
    }

    public void setLangTranslated(final String langTranslated) {
        this.langTranslated = langTranslated;
    }

    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }
}
