package com.sami.usuarios.infrastructure.inbound.rest;

import com.sami.usuarios.application.result.SesionIniciada;
import com.sami.usuarios.application.service.UsuarioService;
import com.sami.usuarios.domain.model.Usuario;
import com.sami.usuarios.infrastructure.inbound.rest.dto.AuthResponse;
import com.sami.usuarios.infrastructure.inbound.rest.dto.LoginRequest;
import com.sami.usuarios.infrastructure.inbound.rest.dto.RegistroRequest;
import com.sami.usuarios.infrastructure.inbound.rest.dto.UsuarioDTO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService service;

    public AuthController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/registro")
    public ResponseEntity<UsuarioDTO> registrar(@Valid @RequestBody RegistroRequest req) {
        Usuario nuevo = service.registrar(req.nombre(), req.email(), req.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioDTO.de(nuevo));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        SesionIniciada sesion = service.login(req.email(), req.password());
        return new AuthResponse(sesion.token(), sesion.tipo(), UsuarioDTO.de(sesion.usuario()));
    }

    @GetMapping("/perfil")
    public UsuarioDTO perfil(Authentication auth) {
        return UsuarioDTO.de(service.buscarPorEmail(auth.getName()));
    }

    @GetMapping("/usuarios")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<UsuarioDTO> listar() {
        return service.listarTodos().stream().map(UsuarioDTO::de).toList();
    }
}
