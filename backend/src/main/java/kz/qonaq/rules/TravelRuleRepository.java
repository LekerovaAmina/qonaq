package kz.qonaq.rules;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TravelRuleRepository extends JpaRepository<TravelRule, UUID> {
    List<TravelRule> findAllByOrderBySortOrderAsc();

    List<TravelRule> findByCategoryOrderBySortOrderAsc(TravelRule.Category category);
}
