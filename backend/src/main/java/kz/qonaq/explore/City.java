package kz.qonaq.explore;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "cities")
public class City {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "name_ru", nullable = false)
    private String nameRu;
    @Column(name = "name_en", nullable = false)
    private String nameEn;
    @Column(name = "name_zh")
    private String nameZh;
    @Column(name = "description_ru")
    private String descriptionRu;
    @Column(name = "description_en")
    private String descriptionEn;
    private double lat;
    private double lng;

    public UUID getId() {
        return this.id;
    }

    public String getNameRu() {
        return this.nameRu;
    }

    public String getNameEn() {
        return this.nameEn;
    }

    public String getNameZh() {
        return this.nameZh;
    }

    public String getDescriptionRu() {
        return this.descriptionRu;
    }

    public String getDescriptionEn() {
        return this.descriptionEn;
    }

    public double getLat() {
        return this.lat;
    }

    public double getLng() {
        return this.lng;
    }

    public void setId(final UUID id) {
        this.id = id;
    }

    public void setNameRu(final String nameRu) {
        this.nameRu = nameRu;
    }

    public void setNameEn(final String nameEn) {
        this.nameEn = nameEn;
    }

    public void setNameZh(final String nameZh) {
        this.nameZh = nameZh;
    }

    public void setDescriptionRu(final String descriptionRu) {
        this.descriptionRu = descriptionRu;
    }

    public void setDescriptionEn(final String descriptionEn) {
        this.descriptionEn = descriptionEn;
    }

    public void setLat(final double lat) {
        this.lat = lat;
    }

    public void setLng(final double lng) {
        this.lng = lng;
    }
}
