package mx.adaptacode.service;

import mx.adaptacode.dto.AuthDtos.*;
import mx.adaptacode.entity.PasswordResetToken;
import mx.adaptacode.entity.Role;
import mx.adaptacode.entity.TeacherInvite;
import mx.adaptacode.entity.User;
import mx.adaptacode.exception.ApiException;
import mx.adaptacode.repository.PasswordResetTokenRepository;
import mx.adaptacode.repository.TeacherInviteRepository;
import mx.adaptacode.repository.UserRepository;
import mx.adaptacode.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final TeacherInviteRepository inviteRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AdaptiveEngineService adaptiveEngineService;

    public AuthService(
            UserRepository userRepository,
            TeacherInviteRepository inviteRepository,
            PasswordResetTokenRepository resetTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AdaptiveEngineService adaptiveEngineService
    ) {
        this.userRepository = userRepository;
        this.inviteRepository = inviteRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.adaptiveEngineService = adaptiveEngineService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Ese correo ya tiene cuenta. Inicia sesión.");
        }

        Role targetRole = req.role() == null ? Role.STUDENT : req.role();
        if (targetRole == Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "INVALID_ROLE", "No es posible registrarse con rol de administrador.");
        }

        TeacherInvite invite = null;
        if (targetRole == Role.TEACHER) {
            if (req.inviteCode() == null || req.inviteCode().isBlank()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVITE_REQUIRED",
                        "Se requiere un código de invitación válido para registrarse como docente.");
            }
            invite = inviteRepository.findByCode(req.inviteCode().trim())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_INVITE",
                            "El código de invitación docente no es válido."));
            if (invite.getUsedAt() != null || invite.getExpiresAt().isBefore(LocalDateTime.now())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "EXPIRED_INVITE",
                        "El código de invitación docente ya fue usado o expiró.");
            }
        }

        User user = new User();
        user.setEmail(email);
        user.setFullName(req.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(targetRole);
        if (req.timezone() != null && !req.timezone().isBlank()) {
            user.setTimezone(req.timezone().trim());
        }
        user = userRepository.save(user);

        if (invite != null) {
            invite.setUsedBy(user);
            invite.setUsedAt(LocalDateTime.now());
            inviteRepository.save(invite);
        }

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Correo o contraseña incorrectos."));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "USER_DISABLED", "La cuenta está deshabilitada.");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Correo o contraseña incorrectos.");
        }
        return buildAuthResponse(user);
    }

    @Transactional
    public void requestPasswordReset(ForgotPasswordRequest req) {
        userRepository.findByEmailIgnoreCase(req.email().trim()).ifPresent(user -> {
            String rawToken = UUID.randomUUID().toString();
            PasswordResetToken token = new PasswordResetToken();
            token.setUser(user);
            token.setTokenHash(sha256(rawToken));
            token.setExpiresAt(LocalDateTime.now().plusMinutes(30));
            resetTokenRepository.save(token);
            // Aquí se integraría el envío por correo (SMTP/proveedor) con rawToken.
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        PasswordResetToken token = resetTokenRepository.findByTokenHash(sha256(req.token().trim()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", "El token no es válido."));

        if (token.getUsedAt() != null || token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EXPIRED_TOKEN", "El token expiró o ya fue utilizado.");
        }

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);

        token.setUsedAt(LocalDateTime.now());
        resetTokenRepository.save(token);
    }

    public UserProfileDto getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Usuario no encontrado."));
        return toProfile(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), toProfile(user));
    }

    private UserProfileDto toProfile(User user) {
        int level = adaptiveEngineService.levelOf(user.getXp());
        return new UserProfileDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getXp(),
                level,
                adaptiveEngineService.levelName(level),
                user.getCurrentStreak()
        );
    }

    private String sha256(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
