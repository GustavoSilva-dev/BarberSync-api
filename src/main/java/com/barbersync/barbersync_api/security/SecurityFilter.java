package com.barbersync.barbersync_api.security;

import com.barbersync.barbersync_api.exception.TokenException;
import com.barbersync.barbersync_api.model.BarberSyncAdmin;
import com.barbersync.barbersync_api.model.BarbeariaUsuario;
import com.barbersync.barbersync_api.model.enums.BsRole;
import com.barbersync.barbersync_api.model.enums.Roles;
import com.barbersync.barbersync_api.repository.BarberSyncAdminRepository;
import com.barbersync.barbersync_api.repository.BarbeariaUsuarioRepository;
import com.barbersync.barbersync_api.repository.UsuariosRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SecurityFilter extends OncePerRequestFilter {

    private static final Pattern BARBEARIA_PATH_PATTERN = Pattern.compile(
            "^/barbearias/([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})(/.*)?$"
    );

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private BarberSyncAdminRepository barberSyncAdminRepository;

    @Autowired
    private BarbeariaUsuarioRepository barbeariaUsuarioRepository;

    @Autowired
    private TokenService tokenService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        try {
            UUID barbeariaIdHeader = null;
            String barbeariaHeader = request.getHeader(BarbeariaContext.HEADER_BARBEARIA_ID);
            if (barbeariaHeader != null && !barbeariaHeader.isBlank()) {
                try {
                    barbeariaIdHeader = UUID.fromString(barbeariaHeader.trim());
                } catch (IllegalArgumentException ex) {
                    escreverErro(response, HttpStatus.BAD_REQUEST, "Header X-Barbearia-Id inválido.");
                    return;
                }
            }

            UUID barbeariaIdPath = extrairBarbeariaIdDoPath(request.getRequestURI());

            if (barbeariaIdHeader != null && barbeariaIdPath != null && !barbeariaIdHeader.equals(barbeariaIdPath)) {
                escreverErro(response, HttpStatus.BAD_REQUEST, "Header X-Barbearia-Id diverge da barbearia informada na URL.");
                return;
            }

            UUID barbeariaId = barbeariaIdPath != null ? barbeariaIdPath : barbeariaIdHeader;

            if (barbeariaId != null) {
                BarbeariaContext.setBarbeariaId(barbeariaId);
            }

            String token = recuperarToken(request);
            if (token != null) {
                String subject;
                try {
                    subject = tokenService.coletarSubject(token);
                } catch (TokenException ex) {
                    escreverErro(response, HttpStatus.UNAUTHORIZED, ex.getMessage());
                    return;
                }

                var usuarioOptional = usuariosRepository.findByEmail(subject);
                if (usuarioOptional.isPresent()) {
                    var usuario = usuarioOptional.get();
                    BsRole bsRole = barberSyncAdminRepository.findByUsuarioId(usuario.getId())
                            .map(BarberSyncAdmin::getBsRole)
                            .orElse(BsRole.USER);

                    Roles roleNaBarbearia = null;
                    if (barbeariaId != null) {
                        roleNaBarbearia = barbeariaUsuarioRepository
                                .findByBarbeariaIdAndUsuarioIdAndAtivoTrue(barbeariaId, usuario.getId())
                                .map(BarbeariaUsuario::getRole)
                                .orElse(null);
                    }

                    var principal = new UsuarioAutenticado(usuario, bsRole, barbeariaId, roleNaBarbearia);
                    var authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }

            filterChain.doFilter(request, response);
        } finally {
            BarbeariaContext.clear();
        }
    }

    public String recuperarToken(HttpServletRequest request) {
        var authenticationHeader = request.getHeader("Authorization");
        if (authenticationHeader == null || authenticationHeader.isBlank()) {
            return null;
        }
        String token = authenticationHeader.trim();
        while (token.regionMatches(true, 0, "Bearer ", 0, 7)) {
            token = token.substring(7).trim();
        }
        return token.isEmpty() ? null : token;
    }

    private UUID extrairBarbeariaIdDoPath(String requestUri) {
        if (requestUri == null) {
            return null;
        }
        Matcher matcher = BARBEARIA_PATH_PATTERN.matcher(requestUri);
        if (matcher.matches()) {
            return UUID.fromString(matcher.group(1));
        }
        return null;
    }

    private void escreverErro(HttpServletResponse response, HttpStatus status, String mensagem) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + mensagem.replace("\"", "\\\"") + "\"}");
    }
}
