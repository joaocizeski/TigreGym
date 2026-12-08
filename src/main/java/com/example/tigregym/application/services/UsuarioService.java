package com.example.tigregym.application.services;

import com.example.tigregym.application.DTOs.CriarAdminRequest;
import com.example.tigregym.application.DTOs.CriarAdminResponse;
import com.example.tigregym.application.DTOs.LoginRequest;
import com.example.tigregym.application.DTOs.LoginResponse;
import com.example.tigregym.application.DTOs.UsuarioLogado;
import com.example.tigregym.application.DTOs.UsuarioRequest;
import com.example.tigregym.application.DTOs.UsuarioResponse;
import com.example.tigregym.application.interfaces.ITokenService;
import com.example.tigregym.domain.entities.Empresa;
import com.example.tigregym.domain.entities.EnumStatusUsuario;
import com.example.tigregym.domain.entities.Usuario;
import com.example.tigregym.domain.repository.EmpresaRepository;
import com.example.tigregym.domain.repository.UsuarioRepository;
import com.example.tigregym.domain.repository.TokenRepository;
import com.example.tigregym.domain.entities.EnumStatusAluno;
import org.springframework.transaction.annotation.Transactional;
import com.example.tigregym.domain.valueobject.CPF;
import com.example.tigregym.domain.valueobject.Email;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import com.example.tigregym.application.interfaces.IUsuarioService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioService implements IUsuarioService {

    @Value("${spring.secret}")
    private String secret;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private ITokenService tokenService;

    @Autowired
    private TokenRepository tokenRepository;

    @Autowired
    private SenhaService senhaService;

    @Transactional
    public LoginResponse validarUsuarioAutenticadoRetornaToken(LoginRequest request) {
        return autenticar(request, false);
    }

    @Transactional
    public LoginResponse validarAlunoAutenticadoRetornaToken(LoginRequest request) {
        return autenticar(request, true);
    }

    private LoginResponse autenticar(LoginRequest request, boolean acessoAluno) {
        if (request == null || !Email.isValidEmail(request.email()) || request.senha() == null) {
            return null;
        }

        List<Usuario> correspondentes = usuarioRepository.findAllByEmail(new Email(request.email())).stream()
                .filter(usuario -> usuario.getStatus() == EnumStatusUsuario.ATIVO)
                .filter(usuario -> acessoAluno
                        ? "ROLE_ALUNO".equals(usuario.getRole())
                        : !"ROLE_ALUNO".equals(usuario.getRole()))
                .filter(usuario -> !acessoAluno || (usuario.getAluno() != null &&
                        usuario.getAluno().getStatus() == EnumStatusAluno.ATIVO))
                .filter(usuario -> senhaService.confere(request.senha(), usuario.getSenha()))
                .toList();

        // E-mail e senha ambiguos entre empresas nao podem abrir uma conta aleatoria.
        if (correspondentes.size() != 1) return null;

        Usuario usuario = correspondentes.get(0);
        // Senhas legadas curtas continuam funcionando; apenas as validas migram no login.
        if (!usuario.getSenha().startsWith("$2") &&
                request.senha().length() >= 8 && request.senha().length() <= 72) {
            usuario.setSenha(senhaService.codificar(request.senha()));
            usuarioRepository.save(usuario);
        }
        return new LoginResponse(tokenService.gerarToken(usuario));
    }

    @Transactional
    public void alterarMinhaSenha(String senhaAtual, String novaSenha) {
        Usuario usuario = usuarioRepository.findById(getUsuarioLogado().id())
                .orElseThrow(() -> new IllegalArgumentException("Conta não encontrada."));
        if (!senhaService.confere(senhaAtual, usuario.getSenha())) {
            throw new IllegalArgumentException("Senha atual incorreta.");
        }
        if (senhaAtual != null && senhaAtual.equals(novaSenha)) {
            throw new IllegalArgumentException("A nova senha precisa ser diferente da atual.");
        }
        usuario.setSenha(senhaService.codificar(novaSenha));
        usuarioRepository.save(usuario);
        // Desativa os tokens antigos, inclusive os de outros navegadores.
        tokenRepository.invalidarPorUsuario(usuario.getId());
    }

    public List<UsuarioResponse> listarTodosUsuariosTable() {

        var usuarioLogado = getUsuarioLogado();

        return usuarioRepository
                .findByEmpresa_IdOrderByStatusAsc(usuarioLogado.empresa_id())
                .stream()
                .filter(u -> !"ROLE_ALUNO".equals(u.getRole()))
                .map(UsuarioResponse::new)
                .toList();
    }

    public CriarAdminResponse criarAdmin(CriarAdminRequest criarAdminRequest) {

        if (!criarAdminRequest.secretKey().equals(secret)) {
            throw new IllegalArgumentException("Chave inválida!");
        }

        Empresa empresa = new Empresa();
        empresa.setRazaoSocial(criarAdminRequest.razaoSocial());
        empresa.setNomeFantasia(criarAdminRequest.nomeFantasia());
        empresa.setCnpj(criarAdminRequest.cnpj());
        empresaRepository.save(empresa);

        Usuario usuarioAdminSalvar = new Usuario();
        usuarioAdminSalvar.setCpf(new CPF(criarAdminRequest.cpf()));
        usuarioAdminSalvar.setNome(criarAdminRequest.nome());
        usuarioAdminSalvar.setSenha(senhaService.codificar(criarAdminRequest.senha()));
        usuarioAdminSalvar.setEmail(new Email(criarAdminRequest.email()));
        usuarioAdminSalvar.setRole("ROLE_ADMIN");
        usuarioAdminSalvar.setEmpresa(empresa);
        usuarioRepository.save(usuarioAdminSalvar);

        return new CriarAdminResponse(
                usuarioAdminSalvar.getId(),
                "Usuário salvo com sucesso!"
        );
    }

    public UsuarioLogado getUsuarioLogado() {
        return (UsuarioLogado) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    public UsuarioResponse salvarUsuario(UsuarioRequest usuario, Long id) {

        var usuarioLogado = getUsuarioLogado();

        var empresaLogada = empresaRepository
                .findById(usuarioLogado.empresa_id())
                .orElse(null);

        if (empresaLogada == null) {
            throw new IllegalStateException("Empresa do usuário não encontrada!");
        }

        if (id == 0L) {
            Usuario usuarioBanco = new Usuario();
            usuarioBanco.setCpf(new CPF(usuario.cpf()));
            usuarioBanco.setNome(usuario.nome());
            usuarioBanco.setSenha(senhaService.codificar(usuario.senha()));
            usuarioBanco.setEmail(new Email(usuario.email()));
            usuarioBanco.setRole("ROLE_USER");
            usuarioBanco.setEmpresa(empresaLogada);
            usuarioRepository.save(usuarioBanco);
            return new UsuarioResponse(usuarioBanco);
        }

        Usuario usuarioBanco = usuarioRepository
                .findByIdAndEmpresa_IdAndStatusNot(
                        id,
                        usuarioLogado.empresa_id(),
                        EnumStatusUsuario.EXCLUIDO
                )
                .orElse(null);

        if (usuarioBanco != null && !"ROLE_ALUNO".equals(usuarioBanco.getRole())) {
            usuarioBanco.setNome(usuario.nome());
            usuarioBanco.setCpf(new CPF(usuario.cpf()));
            usuarioBanco.setEmail(new Email(usuario.email()));
            if (usuario.senha() != null && !usuario.senha().isBlank()) {
                usuarioBanco.setSenha(senhaService.codificar(usuario.senha()));
            }

            usuarioRepository.save(usuarioBanco);
            return new UsuarioResponse(usuarioBanco);
        }

        return null;
    }

    public UsuarioResponse buscarPorId(Long id) {

        var usuarioLogado = getUsuarioLogado();

        Usuario usuario = usuarioRepository
                .findByIdAndEmpresa_IdAndStatusNot(
                        id,
                        usuarioLogado.empresa_id(),
                        EnumStatusUsuario.EXCLUIDO
                )
                .orElse(null);

        if (usuario == null || "ROLE_ALUNO".equals(usuario.getRole())) {
            return null;
        }

        return new UsuarioResponse(usuario);
    }

    public boolean atualizarStatus(EnumStatusUsuario status, Long id) {

        var usuarioLogado = getUsuarioLogado();

        Usuario usuarioBanco = usuarioRepository
                .findByIdAndEmpresa_IdAndStatusNot(
                        id,
                        usuarioLogado.empresa_id(),
                        EnumStatusUsuario.EXCLUIDO
                )
                .orElse(null);

        if (usuarioBanco != null && !"ROLE_ALUNO".equals(usuarioBanco.getRole())) {
            usuarioBanco.setStatus(status);
            usuarioRepository.save(usuarioBanco);
            return true;
        }

        return false;
    }

    public UsuarioResponse BuscarUsuariologado() {

        try {
            var usuarioLogado = getUsuarioLogado();

            return usuarioRepository
                    .findByIdAndEmpresa_IdAndStatusNot(
                            usuarioLogado.id(),
                            usuarioLogado.empresa_id(),
                            EnumStatusUsuario.EXCLUIDO
                    )
                    .stream()
                    .map(UsuarioResponse::new)
                    .findFirst()
                    .orElse(null);

        } catch (Exception e) {
            throw new RuntimeException("Erro ao buscar usuário logado");
        }
    }
}
