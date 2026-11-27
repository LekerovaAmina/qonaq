package kz.qonaq.park;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "parks")
public class Park {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "name_ru", nullable = false)
    private String nameRu;
    @Column(name = "name_en", nullable = false)
    private String nameEn;
    private double lat;
    private double lng;
    /**
     * Комфортная вместимость (человек одновременно) — задаёт админ
     */
    @Column(name = "comfort_capacity", nullable = false)
    private int comfortCapacity;
    /**
     * Откуда считаем пробки (обычно ближайший крупный город)
     */
    @Column(name = "route_origin_lat", nullable = false)
    private double routeOriginLat;
    @Column(name = "route_origin_lng", nullable = false)
    private double routeOriginLng;

    public UUID getId() {
        return this.id;
    }

    public String getNameRu() {
        return this.nameRu;
    }

    public String getNameEn() {
        return this.nameEn;
    }

    public double getLat() {
        return this.lat;
    }

    public double getLng() {
        return this.lng;
    }

    /**
     * Комфортная вместимость (человек одновременно) — задаёт админ
     */
    public int getComfortCapacity() {
        return this.comfortCapacity;
    }

    /**
     * Откуда считаем пробки (обычно ближайший крупный город)
     */
    public double getRouteOriginLat() {
        return this.routeOriginLat;
    }

    public double getRouteOriginLng() {
        return this.routeOriginLng;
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

    public void setLat(final double lat) {
        this.lat = lat;
    }

    public void setLng(final double lng) {
        this.lng = lng;
    }

    /**
     * Комфортная вместимость (человек одновременно) — задаёт админ
     */
    public void setComfortCapacity(final int comfortCapacity) {
        this.comfortCapacity = comfortCapacity;
    }

    /**
     * Откуда считаем пробки (обычно ближайший крупный город)
     */
    public void setRouteOriginLat(final double routeOriginLat) {
        this.routeOriginLat = routeOriginLat;
    }

    public void setRouteOriginLng(final double routeOriginLng) {
        this.routeOriginLng = routeOriginLng;
    }
}
