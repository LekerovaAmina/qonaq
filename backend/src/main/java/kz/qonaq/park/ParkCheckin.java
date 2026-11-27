package kz.qonaq.park;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "park_checkins")
public class ParkCheckin {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "park_id", nullable = false)
    private UUID parkId;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    /**
     * UUID, созданный на телефоне: офлайн-очередь может прислать одно действие дважды
     */
    @Column(name = "client_uuid", nullable = false, unique = true)
    private UUID clientUuid;
    @Column(name = "checked_in_at", nullable = false)
    private Instant checkedInAt;

    public UUID getId() {
        return this.id;
    }

    public UUID getParkId() {
        return this.parkId;
    }

    public UUID getUserId() {
        return this.userId;
    }

    /**
     * UUID, созданный на телефоне: офлайн-очередь может прислать одно действие дважды
     */
    public UUID getClientUuid() {
        return this.clientUuid;
    }

    public Instant getCheckedInAt() {
        return this.checkedInAt;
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

    /**
     * UUID, созданный на телефоне: офлайн-очередь может прислать одно действие дважды
     */
    public void setClientUuid(final UUID clientUuid) {
        this.clientUuid = clientUuid;
    }

    public void setCheckedInAt(final Instant checkedInAt) {
        this.checkedInAt = checkedInAt;
    }
}
