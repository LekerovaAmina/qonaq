package kz.qonaq.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ExperienceRepository extends JpaRepository<Experience, UUID> {

    @Query("""
            select e from Experience e join fetch e.owner o
            where e.published = true and o.verified = true
              and (:type is null or e.type = :type)
              and (:city = '' or lower(e.city) = :city)
              and (:parkId is null or e.parkId = :parkId)
            order by e.ratingAvg desc nulls last, e.createdAt desc
            """)
    /** city передавать в нижнем регистре или "" — без фильтра (null в lower() ломает PostgreSQL) */
    List<Experience> search(@Param("type") ExperienceType type,
                            @Param("city") String city,
                            @Param("parkId") UUID parkId);

    List<Experience> findByOwnerId(UUID ownerId);

    List<Experience> findByParkId(UUID parkId);
}
