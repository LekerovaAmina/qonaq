package kz.qonaq.rules;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * Правило поведения для туриста: закон со штрафом, обычай или практический совет.
 */
@Entity
@Table(name = "travel_rules")
public class TravelRule {

    public enum Category {
        LAW, CUSTOM, TABLE, PRACTICAL;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;
    /**
     * true = "так делать нужно", false = "так делать нельзя"
     */
    @Column(name = "is_do", nullable = false)
    private boolean isDo;
    @Column(name = "title_ru", nullable = false)
    private String titleRu;
    @Column(name = "title_en", nullable = false)
    private String titleEn;
    @Column(name = "body_ru", nullable = false)
    private String bodyRu;
    @Column(name = "body_en", nullable = false)
    private String bodyEn;
    /**
     * Штраф в МРП (для законов); в тенге пересчитываем по текущему МРП
     */
    @Column(name = "fine_mrp")
    private Integer fineMrp;
    @Column(name = "repeat_fine_mrp")
    private Integer repeatFineMrp;
    /**
     * Например "ст. 434-2 КоАП РК"
     */
    @Column(name = "legal_ref")
    private String legalRef;
    @Column(name = "source_url")
    private String sourceUrl;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public UUID getId() {
        return this.id;
    }

    public Category getCategory() {
        return this.category;
    }

    /**
     * true = "так делать нужно", false = "так делать нельзя"
     */
    public boolean isDo() {
        return this.isDo;
    }

    public String getTitleRu() {
        return this.titleRu;
    }

    public String getTitleEn() {
        return this.titleEn;
    }

    public String getBodyRu() {
        return this.bodyRu;
    }

    public String getBodyEn() {
        return this.bodyEn;
    }

    /**
     * Штраф в МРП (для законов); в тенге пересчитываем по текущему МРП
     */
    public Integer getFineMrp() {
        return this.fineMrp;
    }

    public Integer getRepeatFineMrp() {
        return this.repeatFineMrp;
    }

    /**
     * Например "ст. 434-2 КоАП РК"
     */
    public String getLegalRef() {
        return this.legalRef;
    }

    public String getSourceUrl() {
        return this.sourceUrl;
    }

    public int getSortOrder() {
        return this.sortOrder;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setCategory(final Category category) {
        this.category = category;
    }

    /**
     * true = "так делать нужно", false = "так делать нельзя"
     */
    public void setDo(final boolean isDo) {
        this.isDo = isDo;
    }

    public void setTitleRu(final String titleRu) {
        this.titleRu = titleRu;
    }

    public void setTitleEn(final String titleEn) {
        this.titleEn = titleEn;
    }

    public void setBodyRu(final String bodyRu) {
        this.bodyRu = bodyRu;
    }

    public void setBodyEn(final String bodyEn) {
        this.bodyEn = bodyEn;
    }

    /**
     * Штраф в МРП (для законов); в тенге пересчитываем по текущему МРП
     */
    public void setFineMrp(final Integer fineMrp) {
        this.fineMrp = fineMrp;
    }

    public void setRepeatFineMrp(final Integer repeatFineMrp) {
        this.repeatFineMrp = repeatFineMrp;
    }

    /**
     * Например "ст. 434-2 КоАП РК"
     */
    public void setLegalRef(final String legalRef) {
        this.legalRef = legalRef;
    }

    public void setSourceUrl(final String sourceUrl) {
        this.sourceUrl = sourceUrl;
    }

    public void setSortOrder(final int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
