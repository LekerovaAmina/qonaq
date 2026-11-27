package kz.qonaq.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kz.qonaq.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailCodeController emailCodes;


    public record RegisterRequest(@Email @NotBlank String email, @NotBlank @Size(min = 6) String password, @NotBlank String fullName, @NotNull Role role, @Pattern(regexp = "en|zh|ru|kk") String language, String phone, String city) {
    }


    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }


    public record UserDto(UUID id, String email, String fullName, Role role, String language, String phone, String city, String bio, String avatarUrl, boolean verified, boolean blocked, String blockedReason, String payoutDetails, boolean emailVerified) {
        public static UserDto from(User u) {
            return new UserDto(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.getLanguage(), u.getPhone(), u.getCity(), u.getBio(), u.getAvatarUrl(), u.isVerified(), u.isBlocked(), u.getBlockedReason(), u.getPayoutDetails(), u.isEmailVerified());
        }
    }


    public record AuthResponse(String token, UserDto user, String devCode) {
    }


    public record PushTokenRequest(@NotBlank @Size(max = 200) String token) {
    }

    /** Телефон присылает Expo push-токен после разрешения уведомлений */
    @PostMapping("/api/v1/users/me/push-token")
    @Transactional
    public void pushToken(@Valid @RequestBody PushTokenRequest req) {
        users.findById(UserPrincipal.current().id()).ifPresent(u -> u.setPushToken(req.token()));
    }

    public record PayoutRequest(@NotBlank @Size(max = 200) String details) {
    }

    /** Реквизиты для выплат хозяину/гиду (Kaspi-номер или IBAN). В MVP выплату делает админ вручную. */
    @PutMapping("/api/v1/users/me/payout")
    @Transactional
    public UserDto payout(@Valid @RequestBody PayoutRequest req) {
        User u = users.findById(UserPrincipal.current().id()).orElseThrow(() -> ApiException.notFound("Пользователь"));
        u.setPayoutDetails(req.details().trim());
        return UserDto.from(u);
    }

    public record UpdateMeRequest(String fullName, @Pattern(regexp = "en|zh|ru|kk") String language, String phone, String city, String bio, String avatarUrl) {
    }

    @PostMapping("/api/v1/auth/register")
    @Transactional
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        if (req.role() == Role.ADMIN) {
            throw ApiException.badRequest("ROLE_NOT_ALLOWED", "Нельзя зарегистрироваться админом");
        }
        if (users.existsByEmailIgnoreCase(req.email())) {
            throw ApiException.conflict("EMAIL_TAKEN", "Этот email уже зарегистрирован");
        }
        User u = new User();
        u.setEmail(req.email().toLowerCase());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setFullName(req.fullName());
        u.setRole(req.role());
        u.setLanguage(req.language() == null ? "en" : req.language());
        u.setPhone(req.phone());
        u.setCity(req.city());
        // Туристов проверять не нужно; хозяева и гиды ждут проверки админом
        u.setVerified(req.role() == Role.TOURIST);
        users.saveAndFlush(u);
        Object devCode = emailCodes.issue(u, "VERIFY").get("devCode");
        return new AuthResponse(jwtService.issue(u), UserDto.from(u), devCode == null ? null : devCode.toString());
    }

    @PostMapping("/api/v1/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        User u = users.findByEmailIgnoreCase(req.email()).filter(x -> passwordEncoder.matches(req.password(), x.getPasswordHash())).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "Неверный email или пароль"));
        return new AuthResponse(jwtService.issue(u), UserDto.from(u), null);
    }

    @GetMapping("/api/v1/users/me")
    public UserDto me() {
        return UserDto.from(users.findById(UserPrincipal.current().id()).orElseThrow(() -> ApiException.notFound("Пользователь")));
    }

    @PutMapping("/api/v1/users/me")
    @Transactional
    public UserDto updateMe(@Valid @RequestBody UpdateMeRequest req) {
        User u = users.findById(UserPrincipal.current().id()).orElseThrow(() -> ApiException.notFound("Пользователь"));
        if (req.fullName() != null) u.setFullName(req.fullName());
        if (req.language() != null) u.setLanguage(req.language());
        if (req.phone() != null) u.setPhone(req.phone());
        if (req.city() != null) u.setCity(req.city());
        if (req.bio() != null) u.setBio(req.bio());
        if (req.avatarUrl() != null) u.setAvatarUrl(req.avatarUrl());
        return UserDto.from(u);
    }

    /**
     * Админ: кто ждёт проверки
     */
    @GetMapping("/api/v1/admin/verifications")
    public java.util.List<UserDto> pendingVerifications() {
        return users.findByRoleInAndVerifiedFalse(java.util.List.of(Role.HOST, Role.GUIDE)).stream().map(UserDto::from).toList();
    }

    /**
     * Админ: одобрить хозяина или гида
     */
    @PostMapping("/api/v1/admin/verifications/{userId}/approve")
    @Transactional
    public UserDto approve(@PathVariable UUID userId) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("Пользователь"));
        u.setVerified(true);
        return UserDto.from(u);
    }

    public AuthController(final UserRepository users, final PasswordEncoder passwordEncoder, final JwtService jwtService, final EmailCodeController emailCodes) {
        this.emailCodes = emailCodes;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }
}
