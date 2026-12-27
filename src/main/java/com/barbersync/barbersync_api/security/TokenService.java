package com.barbersync.barbersync_api.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.barbersync.barbersync_api.exception.TokenException;
import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.BsRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class TokenService {

    @Value("${api.security.secret}")
    private String secret;

    public String gerarToken(Usuario usuario, BsRole bsRole) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            BsRole roleEfetiva = bsRole != null ? bsRole : BsRole.USER;
            return JWT.create()
                    .withIssuer("barbersync-system")
                    .withSubject(usuario.getEmail())
                    .withClaim("usuarioId", usuario.getId())
                    .withClaim("bsRole", roleEfetiva.name())
                    .withExpiresAt(dataExpiracao())
                    .sign(algorithm);
        } catch (JWTCreationException exception) {
            throw new RuntimeException("Erro ao gerar token: " + exception.getMessage());
        }
    }

    private Instant dataExpiracao() {
        return LocalDateTime.now()
                .plusHours(2)
                .toInstant(ZoneOffset.of("-03:00"));
    }

    public String coletarSubject(String token) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            return JWT.require(algorithm)
                    .withIssuer("barbersync-system")
                    .build()
                    .verify(token)
                    .getSubject();
        } catch (JWTVerificationException exception) {
            throw new TokenException("Token JWT inválido ou expirado.");
        }
    }
}
