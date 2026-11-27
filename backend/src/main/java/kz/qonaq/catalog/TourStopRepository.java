package kz.qonaq.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TourStopRepository extends JpaRepository<TourStop, UUID> {
    List<TourStop> findByExperienceIdOrderByOrderNoAsc(UUID experienceId);
}
