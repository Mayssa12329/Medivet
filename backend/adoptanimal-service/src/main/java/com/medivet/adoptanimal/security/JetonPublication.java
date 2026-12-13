package com.medivet.adoptanimal.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.crypto.SecretKey;
import java.util.List;
import java.util.Optional;

/**
 * Lecture du JWT emis par auth-service pour l'endpoint de publication d'annonce.
 *
 * <p>La regle metier n'autorise que le proprietaire (role UTILISATEUR) et le
 * veterinaire (role VETERINAIRE) a mettre un animal a l'adoption.</p>
 */
@Component
public class JetonPublication {

    private static final List<String> ROLES_AUTORISES = List.of("UTILISATEUR", "VETERINAIRE");

    private final SecretKey cle;

    public JetonPublication(@Value("${jwt.secret:MedivetSecretKey2024SuperLongueClePourLaSecuriteJWT!}") String secret) {
        this.cle = Keys.hmacShaKeyFor(secret.getBytes());
    }

    /** Renseigne l'utilisateur connecte (role + id) si le jeton est valide et autorise. */
    public Optional<UtilisateurCourant> utilisateurAutorise() {
        String entete = enteteAuthorization();
        if (entete == null || !entete.startsWith("Bearer ")) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(cle)
                    .build()
                    .parseSignedClaims(entete.substring(7))
                    .getPayload();
            String role = claims.get("role") != null ? claims.get("role").toString().trim().toUpperCase() : null;
            if (role == null || !ROLES_AUTORISES.contains(role)) {
                return Optional.empty();
            }
            Long userId = claims.get("userId") instanceof Number n ? n.longValue() : null;
            return Optional.of(new UtilisateurCourant(userId, role));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private String enteteAuthorization() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes servlet) {
            return servlet.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
        }
        return null;
    }

    public record UtilisateurCourant(Long userId, String role) {
    }
}
