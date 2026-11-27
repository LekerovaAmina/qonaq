package kz.qonaq.explore;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PlaceRepository extends JpaRepository<Place, UUID> {

    @Query("""
            select p from Place p left join fetch p.city c
            where (:type is null or p.type = :type)
              and (:cityId is null or c.id = :cityId)
            order by p.nameRu
            """)
    List<Place> search(@Param("type") PlaceType type, @Param("cityId") UUID cityId);
}
