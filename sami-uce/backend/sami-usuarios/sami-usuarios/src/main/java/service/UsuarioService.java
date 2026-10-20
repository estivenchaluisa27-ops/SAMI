package com.sami.usuarios.service;

import com.sami.usuarios.dto.AuthResponse;
import com.sami.usuarios.dto.LoginRequest;
import com.sami.usuarios.dto.RegistroRequest;
import com.sami.usuarios.dto.UsuarioDTO;
import com.sami.usuarios.model.Rol;
import com.sami.usuarios.model.Usuario;
import com.sami.usuarios.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.repo = repo;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UsuarioDTO registrar(RegistroRequest req) {
        String emailNormalizado = req.email().toLowerCase().trim();
        if (repo.existsByEmail(emailNormalizado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ya existe un usuario con ese email");
        }
        Usuario u = new Usuario();
        u.setNombre(req.nombre().trim());
        u.setEmail(emailNormalizado);
        u.setPassword(passwordEncoder.encode(req.password()));
        u.setRol(Rol.USUARIO);
        repo.save(u);
        return UsuarioDTO.de(u);
    }

    public AuthResponse login(LoginRequest req) {
        String emailNormalizado = req.email().toLowerCase().trim();
        Usuario u = repo.findByEmail(emailNormalizado)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Credenciales invalidas"));

        if (!passwordEncoder.matches(req.password(), u.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Credenciales invalidas");
        }

        String token = jwtService.generarToken(u.getEmail(), u.getRol().name());
        return new AuthResponse(token, "Bearer", UsuarioDTO.de(u));
    }

    public UsuarioDTO buscarPorEmail(String email) {
        return repo.findByEmail(email)
                .map(UsuarioDTO::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"));
    }

    public List<UsuarioDTO> listarTodos() {
        return repo.findAll().stream()
                .map(UsuarioDTO::de)
                .toList();
    }
}