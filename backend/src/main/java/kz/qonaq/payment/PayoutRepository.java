package kz.qonaq.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PayoutRepository extends JpaRepository<Payout, UUID> {
    List<Payout> findByHostIdOrderByCreatedAtDesc(UUID hostId);

    List<Payout> findByStatus(Payout.Status status);
}
