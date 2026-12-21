package mx.adaptacode.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mx.adaptacode.entity.Role;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Size(min = 4, max = 100) String password,
            Role role,
            String inviteCode,
            String timezone
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank @Email String email
    ) {}

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 4, max = 100) String newPassword
    ) {}

    public record UserProfileDto(
            Long id,
            String fullName,
            String email,
            Role role,
            int xp,
            int level,
            String levelName,
            int currentStreak
    ) {}

    public record AuthResponse(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            UserProfileDto user
    ) {}
}
