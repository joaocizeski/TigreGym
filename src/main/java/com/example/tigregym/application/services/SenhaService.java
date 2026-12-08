package com.example.tigregym.application.services;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class SenhaService {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public boolean confere(String digitada, String armazenada) {
        if (digitada == null || armazenada == null) return false;
        if (armazenada.startsWith("$2")) return encoder.matches(digitada, armazenada);
        // Contas antigas guardavam senhas sem hash; migram para BCrypt no login.
        return MessageDigest.isEqual(digitada.getBytes(StandardCharsets.UTF_8),
                armazenada.getBytes(StandardCharsets.UTF_8));
    }

    public String codificar(String senha) {
        if (senha == null || senha.length() < 8 || senha.length() > 72) {
            throw new IllegalArgumentException("A senha deve ter entre 8 e 72 caracteres.");
        }
        return encoder.encode(senha);
    }
}
