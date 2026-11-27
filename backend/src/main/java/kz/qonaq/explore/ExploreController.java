package kz.qonaq.explore;

import kz.qonaq.common.ApiException;
import kz.qonaq.common.Lang;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

/**
 * Карта Казахстана: природные места, города, исторические памятники.
 */
@RestController
@RequestMapping("/api/v1")
@Transactional(readOnly = true)
public class ExploreController {
    private final PlaceRepository places;
    private final CityRepository cities;


    public record CityDto(UUID id, String name, String description, double lat, double lng) {
        static CityDto from(City c, String lang) {
            return new CityDto(c.getId(), Lang.pick(lang, c.getNameRu(), c.getNameEn(), c.getNameZh()), Lang.pick(lang, c.getDescriptionRu(), c.getDescriptionEn()), c.getLat(), c.getLng());
        }
    }


    public record PlaceDto(UUID id, PlaceType type, String name, String description, String tip, UUID cityId, String cityName, String region, Integer distanceFromCityKm, String photoUrl, String photoQuery, boolean unesco, double lat, double lng, UUID parkId) {
        static PlaceDto from(Place p, String lang) {
            City c = p.getCity();
            return new PlaceDto(p.getId(), p.getType(), Lang.pick(lang, p.getNameRu(), p.getNameEn(), p.getNameZh()), Lang.pick(lang, p.getDescriptionRu(), p.getDescriptionEn()), Lang.pick(lang, p.getTipRu(), p.getTipEn()), c == null ? null : c.getId(), c == null ? null : Lang.pick(lang, c.getNameRu(), c.getNameEn(), c.getNameZh()), p.getRegion(), p.getDistanceFromCityKm(), p.getPhotoUrl(),
                    p.getPhotoQuery() != null ? p.getPhotoQuery() : p.getNameRu(), p.isUnesco(), p.getLat(), p.getLng(), p.getParkId());
        }
    }

    /**
     * Все точки для карты. Фильтры: type=NATURE|CITY_SIGHT|MONUMENT, cityId.
     */
    @GetMapping("/places")
    public List<PlaceDto> places(@RequestParam(required = false) PlaceType type, @RequestParam(required = false) UUID cityId, @RequestParam(defaultValue = "en") String lang) {
        return places.search(type, cityId).stream().map(p -> PlaceDto.from(p, lang)).toList();
    }

    @GetMapping("/places/{id}")
    public PlaceDto place(@PathVariable UUID id, @RequestParam(defaultValue = "en") String lang) {
        return places.findById(id).map(p -> PlaceDto.from(p, lang)).orElseThrow(() -> ApiException.notFound("Место"));
    }

    @GetMapping("/cities")
    public List<CityDto> cities(@RequestParam(defaultValue = "en") String lang) {
        return cities.findAll().stream().map(c -> CityDto.from(c, lang)).toList();
    }

    /**
     * Город → его популярные места и памятники
     */
    @GetMapping("/cities/{id}/places")
    public List<PlaceDto> cityPlaces(@PathVariable UUID id, @RequestParam(required = false) PlaceType type, @RequestParam(defaultValue = "en") String lang) {
        if (!cities.existsById(id)) throw ApiException.notFound("Город");
        return places.search(type, id).stream().map(p -> PlaceDto.from(p, lang)).toList();
    }

    public ExploreController(final PlaceRepository places, final CityRepository cities) {
        this.places = places;
        this.cities = cities;
    }
}
