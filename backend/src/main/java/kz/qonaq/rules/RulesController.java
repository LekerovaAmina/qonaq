package kz.qonaq.rules;

import kz.qonaq.common.Lang;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

/**
 * Правила поведения в Казахстане для иностранца + разговорник.
 */
@RestController
@RequestMapping("/api/v1")
public class RulesController {
    private final TravelRuleRepository rules;
    private final PhrasebookService phrasebook;
    @Value("${qonaq.mrp}")
    private int mrp;


    public record RuleDto(UUID id, TravelRule.Category category, boolean isDo, String title, String body, Integer fineMrp, Integer fineKzt, Integer repeatFineMrp, Integer repeatFineKzt, String legalRef, String sourceUrl) {
    }

    /**
     * category = LAW | CUSTOM | TABLE | PRACTICAL (необязательно)
     */
    @GetMapping("/rules")
    public List<RuleDto> rules(@RequestParam(required = false) TravelRule.Category category, @RequestParam(defaultValue = "en") String lang) {
        List<TravelRule> list = category == null ? rules.findAllByOrderBySortOrderAsc() : rules.findByCategoryOrderBySortOrderAsc(category);
        return list.stream().map(r -> toDto(r, lang)).toList();
    }

    @GetMapping("/phrasebook")
    public List<PhrasebookService.Phrase> phrasebook() {
        return phrasebook.all();
    }

    RuleDto toDto(TravelRule r, String lang) {
        return new RuleDto(r.getId(), r.getCategory(), r.isDo(), Lang.pick(lang, r.getTitleRu(), r.getTitleEn()), Lang.pick(lang, r.getBodyRu(), r.getBodyEn()), r.getFineMrp(), r.getFineMrp() == null ? null : r.getFineMrp() * mrp, r.getRepeatFineMrp(), r.getRepeatFineMrp() == null ? null : r.getRepeatFineMrp() * mrp, r.getLegalRef(), r.getSourceUrl());
    }

    public RulesController(final TravelRuleRepository rules, final PhrasebookService phrasebook) {
        this.rules = rules;
        this.phrasebook = phrasebook;
    }
}
