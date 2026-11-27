package kz.qonaq.catalog;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;

/**
 * Для демо: при старте у каждого впечатления без будущих слотов создаём слоты на 7 дней вперёд.
 * Так данные всегда "свежие", в какой бы день ни показывали проект.
 */
@Component
public class DemoSlotSeeder implements ApplicationRunner {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DemoSlotSeeder.class);
    private static final ZoneId ALMATY = ZoneId.of("Asia/Almaty");
    private final ExperienceRepository experiences;
    private final SlotRepository slots;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Instant now = Instant.now();
        int created = 0;
        for (Experience e : experiences.findAll()) {
            if (slots.existsByExperienceIdAndStartsAtAfter(e.getId(), now)) continue;
            LocalTime time = switch (e.getType()) {
                case TOUR -> LocalTime.of(7, 0);
                case MASTERCLASS -> LocalTime.of(12, 0);
                case HOME_DINNER -> LocalTime.of(19, 0);
            };
            LocalDate today = LocalDate.now(ALMATY);
            for (int d = 1; d <= 7; d++) {
                Slot s = new Slot();
                s.setExperience(e);
                s.setStartsAt(ZonedDateTime.of(today.plusDays(d), time, ALMATY).toInstant());
                s.setSeatsTotal(e.getMaxGuests());
                s.setSeatsLeft(e.getMaxGuests());
                slots.save(s);
                created++;
            }
        }
        if (created > 0) log.info("Demo: создано {} слотов на ближайшие 7 дней", created);
    }

    public DemoSlotSeeder(final ExperienceRepository experiences, final SlotRepository slots) {
        this.experiences = experiences;
        this.slots = slots;
    }
}
