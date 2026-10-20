package com.sami.usuarios.controller;

import com.sami.usuarios.dto.AuthResponse;
import com.sami.usuarios.dto.LoginRequest;
import com.sami.usuarios.dto.RegistroRequest;
import com.sami.usuarios.dto.UsuarioDTO;
import com.sami.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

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
        UsuarioDTO nuevo = service.registrar(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevo);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return service.login(req);
    }

    @GetMapping("/perfil")
    public UsuarioDTO perfil(Authentication auth) {
        return service.buscarPorEmail(auth.getName());
    }

    @GetMapping("/usuarios")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<UsuarioDTO> listar() {
        return service.listarTodos();
    }
}