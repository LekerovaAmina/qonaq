package kz.qonaq.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

/** Экран «Переводчик»: любое направление между zh / en / ru / kk. */
@RestController
@RequestMapping("/api/v1/translate")
public class TranslateController {
    private final AiTranslationClient translator;

    public TranslateController(AiTranslationClient translator) {
        this.translator = translator;
    }

    public record TranslateRequest(@NotBlank @Size(max = 1000) String text,
                                   @Pattern(regexp = "en|zh|ru|kk") String from,
                                   @Pattern(regexp = "en|zh|ru|kk") String to) {}
    public record TranslateResponse(String text, String engine) {}

    @PostMapping
    public TranslateResponse translate(@Valid @RequestBody TranslateRequest r) {
        if (r.from().equals(r.to())) return new TranslateResponse(r.text(), "same");
        return translator.translate(r.text(), r.from(), r.to())
                .map(t -> new TranslateResponse(t, translator.lastEngine()))
                .orElse(new TranslateResponse(null, "none"));
    }
}
