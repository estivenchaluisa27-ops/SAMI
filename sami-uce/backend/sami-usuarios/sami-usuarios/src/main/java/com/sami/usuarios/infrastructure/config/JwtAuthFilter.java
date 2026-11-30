package com.sami.usuarios.infrastructure.config;

import com.sami.usuarios.domain.model.Email;
import com.sami.usuarios.domain.port.TokenPort;
import com.sami.usuarios.domain.port.UsuarioRepositoryPort;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String PREFIX = "Bearer ";

    private final TokenPort tokens;
    private final UsuarioRepositoryPort repositorio;

    public JwtAuthFilter(TokenPort tokens, UsuarioRepositoryPort repositorio) {
        this.tokens = tokens;
        this.repositorio = repositorio;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header == null || !header.startsWith(PREFIX)) {
            chain.doFilter(request, response);
            return;
        }

        String token = header.substring(PREFIX.length());

        if (!tokens.esValido(token)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            String email = tokens.extraerEmail(token);
            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Email correo = new Email(email);
                repositorio.buscarPorEmail(correo).ifPresent(u -> {
                    var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol().name()));
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            u.getEmail().valor(), null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });
            }
        } catch (Exception ignored) {
        }

        chain.doFilter(request, response);
    }
}
