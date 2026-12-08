package com.example.tigregym.application.services;

import com.example.tigregym.domain.entities.*;
import com.example.tigregym.domain.interfaces.IEmailExternalRepository;
import com.example.tigregym.domain.repository.*;
import com.example.tigregym.domain.valueobject.Email;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class RecuperacaoSenhaService {

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RecuperacaoSenhaRepository recuperacaoRepository;
    @Autowired private TokenRepository tokenRepository;
    @Autowired private SenhaService senhaService;
    @Autowired private IEmailExternalRepository emailRepository;

    @Value("${FRONTEND_URL:https://tigregym-1.onrender.com}")
    private String enderecoFrontend;

    private final SecureRandom aleatorio = new SecureRandom();

    @Transactional
    public void solicitar(String email, String tipo) {
        // A resposta nao revela se o e-mail existe no sistema.
        if (!emailRepository.configurado()) {
            throw new IllegalStateException("O serviço de e-mail ainda não foi configurado.");
        }
        if (!Email.isValidEmail(email)) return;
        String papel = "ALUNO".equalsIgnoreCase(tipo) ? "ROLE_ALUNO" : "ROLE_USER";
        List<Usuario> contas = usuarioRepository.findAllByEmail(new Email(email.trim())).stream()
                .filter(u -> u.getStatus() == EnumStatusUsuario.ATIVO)
                .filter(u -> papel.equals("ROLE_ALUNO") ? "ROLE_ALUNO".equals(u.getRole())
                        : !"ROLE_ALUNO".equals(u.getRole()))
                .toList();
        if (contas.size() != 1) return;

        Usuario usuario = contas.get(0);
        LocalDateTime agora = LocalDateTime.now();
        var recente = recuperacaoRepository.findFirstByUsuario_IdOrderByCriadoEmDesc(usuario.getId());
        if (recente.isPresent() && recente.get().getCriadoEm().isAfter(agora.minusMinutes(2))) return;

        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RecuperacaoSenha registro = new RecuperacaoSenha();
        registro.setUsuario(usuario);
        registro.setTokenHash(hash(token));
        registro.setCriadoEm(agora);
        registro.setExpiraEm(agora.plusMinutes(30));
        recuperacaoRepository.save(registro);

        String url = enderecoFrontend.replaceAll("/+$", "") + "/redefinir-senha?token=" + token;
        emailRepository.enviarEmail(usuario.getEmail().toString(),
                "TigreGym - Recuperação de senha",
                "Recebemos um pedido para redefinir sua senha.\n\n"
                + "Use o link abaixo (válido por 30 minutos):\n" + url + "\n\n"
                + "Se não foi você, ignore esta mensagem.");
    }

    @Transactional
    public void redefinir(String token, String novaSenha) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{40,60}")) {
            throw new IllegalArgumentException("Link de recuperação inválido.");
        }
        RecuperacaoSenha registro = recuperacaoRepository.findByTokenHashAndUtilizadoFalse(hash(token))
                .orElseThrow(() -> new IllegalArgumentException("Link inválido ou já utilizado."));
        if (!registro.getExpiraEm().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Este link expirou. Solicite outro.");
        }
        Usuario usuario = registro.getUsuario();
        if (usuario.getStatus() != EnumStatusUsuario.ATIVO) {
            throw new IllegalArgumentException("A conta está inativa.");
        }
        usuario.setSenha(senhaService.codificar(novaSenha));
        registro.setUtilizado(true);
        usuarioRepository.save(usuario);
        recuperacaoRepository.save(registro);
        tokenRepository.invalidarPorUsuario(usuario.getId());
    }

    private String hash(String texto) {
        try {
            byte[] resumo = MessageDigest.getInstance("SHA-256")
                    .digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo de segurança indisponível", e);
        }
    }
}
