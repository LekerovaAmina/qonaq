package kz.qonaq.park;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface ParkRepository extends JpaRepository<Park, UUID> {
}

interface ParkCheckinRepository extends JpaRepository<ParkCheckin, UUID> {
    long countByParkIdAndCheckedInAtAfter(UUID parkId, Instant after);

    boolean existsByClientUuid(UUID clientUuid);
}

interface ParkIssueRepository extends JpaRepository<ParkIssue, UUID> {
    List<ParkIssue> findByParkIdOrderByCreatedAtDesc(UUID parkId);

    List<ParkIssue> findByStatusNotOrderByCreatedAtDesc(ParkIssue.Status status);

    Optional<ParkIssue> findByClientUuid(UUID clientUuid);
}

interface ParkLoadSnapshotRepository extends JpaRepository<ParkLoadSnapshot, UUID> {
    Optional<ParkLoadSnapshot> findFirstByParkIdOrderByCalculatedAtDesc(UUID parkId);
}
