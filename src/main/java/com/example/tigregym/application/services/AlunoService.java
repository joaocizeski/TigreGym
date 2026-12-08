package com.example.tigregym.application.services;

import com.example.tigregym.application.DTOs.AlunoRequest;
import com.example.tigregym.application.DTOs.AlunoResponse;
import com.example.tigregym.domain.entities.Aluno;
import com.example.tigregym.domain.entities.Usuario;
import com.example.tigregym.domain.repository.UsuarioRepository;
import org.springframework.transaction.annotation.Transactional;
import com.example.tigregym.domain.entities.EnumStatusAluno;
import com.example.tigregym.domain.repository.AlunoRepository;
import com.example.tigregym.domain.repository.EmpresaRepository;
import com.example.tigregym.domain.valueobject.CPF;
import com.example.tigregym.domain.valueobject.Email;
import com.example.tigregym.domain.valueobject.Telefone;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.tigregym.application.interfaces.IAlunoService;
import com.example.tigregym.application.interfaces.IUsuarioService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlunoService implements IAlunoService {

    @Autowired
    private AlunoRepository alunoRepository;

    @Autowired
    private IUsuarioService usuarioService;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private SenhaService senhaService;

    public List<AlunoResponse> listarTodosAlunoTable() {

        var usuarioLogado = usuarioService.getUsuarioLogado();

        return alunoRepository
                .findByEmpresa_IdOrderByStatusAsc(usuarioLogado.empresa_id())
                .stream()
                .map(AlunoResponse::new)
                .toList();
    }

    @Transactional
    public AlunoResponse salvarAluno(AlunoRequest aluno, Long id) {

        var usuarioLogado = usuarioService.getUsuarioLogado();

        var empresaLogada = empresaRepository
                .findById(usuarioLogado.empresa_id())
                .orElse(null);

        if (empresaLogada == null) {
            throw new IllegalStateException("Empresa do usuário não encontrada!");
        }

        if (id == 0L) {
            Aluno alunoBanco = new Aluno();
            alunoBanco.setNome(aluno.nome());
            alunoBanco.setCpf(new CPF(aluno.cpf()));
            alunoBanco.setDataNascimento(aluno.dataNascimento());
            alunoBanco.setTelefone(new Telefone(aluno.telefone()));
            alunoBanco.setEmail(new Email(aluno.email()));
            alunoBanco.setCep(aluno.cep());
            alunoBanco.setLogradouro(aluno.logradouro());

            if (aluno.numero() == null || aluno.numero().isBlank()) {
                alunoBanco.setNumero("S/N");
            } else if (aluno.numero().matches("\\d+")) {
                alunoBanco.setNumero(aluno.numero());
            } else {
                throw new IllegalArgumentException("Número deve conter apenas números!");
            }

            alunoBanco.setComplemento(aluno.complemento());
            alunoBanco.setBairro(aluno.bairro());
            alunoBanco.setCidade(aluno.cidade());
            alunoBanco.setUf(aluno.uf());
            alunoBanco.setEmpresa(empresaLogada);

            alunoRepository.save(alunoBanco);
            configurarAcesso(alunoBanco, aluno.senhaAcesso());
            return new AlunoResponse(alunoBanco);
        }

        Aluno alunoBanco = alunoRepository
                .findByIdAndEmpresa_IdAndStatusNot(
                        id,
                        usuarioLogado.empresa_id(),
                        EnumStatusAluno.EXCLUIDO
                )
                .orElse(null);

        if (alunoBanco != null) {
            alunoBanco.setNome(aluno.nome());
            alunoBanco.setCpf(new CPF(aluno.cpf()));
            alunoBanco.setDataNascimento(aluno.dataNascimento());
            alunoBanco.setTelefone(new Telefone(aluno.telefone()));
            alunoBanco.setEmail(new Email(aluno.email()));
            alunoBanco.setCep(aluno.cep());
            alunoBanco.setLogradouro(aluno.logradouro());

            if (aluno.numero() == null || aluno.numero().isBlank()) {
                alunoBanco.setNumero("S/N");
            } else if (aluno.numero().matches("\\d+")) {
                alunoBanco.setNumero(aluno.numero());
            } else {
                throw new IllegalArgumentException("Número deve conter apenas números!");
            }

            alunoBanco.setComplemento(aluno.complemento());
            alunoBanco.setBairro(aluno.bairro());
            alunoBanco.setCidade(aluno.cidade());
            alunoBanco.setUf(aluno.uf());

            alunoRepository.save(alunoBanco);
            configurarAcesso(alunoBanco, aluno.senhaAcesso());
            return new AlunoResponse(alunoBanco);
        }

        return null;
    }

    // O funcionário define a senha inicial; depois o aluno pode alterá-la na própria conta.
    private void configurarAcesso(Aluno aluno, String senhaInicial) {
        Long empresaId = aluno.getEmpresa().getId();
        Usuario conta = usuarioRepository.findByAluno_IdAndEmpresa_Id(aluno.getId(), empresaId)
                .orElse(null);
        boolean possuiSenha = senhaInicial != null && !senhaInicial.isBlank();
        if (conta == null && !possuiSenha) return;

        String email = aluno.getEmail().toString();
        Long contaId = conta == null ? null : conta.getId();
        boolean emailEmUso = usuarioRepository.findAllByEmail(new Email(email)).stream()
                .anyMatch(u -> !u.getId().equals(contaId));
        if (emailEmUso) {
            throw new IllegalArgumentException("Este e-mail já pertence a outra conta. Informe outro para o aluno.");
        }

        if (conta == null) {
            conta = new Usuario();
            conta.setEmpresa(aluno.getEmpresa());
            conta.setAluno(aluno);
            conta.setRole("ROLE_ALUNO");
        }
        conta.setNome(aluno.getNome());
        conta.setCpf(aluno.getCpf());
        conta.setEmail(new Email(email));
        if (possuiSenha) conta.setSenha(senhaService.codificar(senhaInicial));
        usuarioRepository.save(conta);
    }

    public AlunoResponse buscarPorId(Long id) {

        var usuarioLogado = usuarioService.getUsuarioLogado();

        Aluno aluno = alunoRepository
                .findByIdAndEmpresa_IdAndStatusNot(
                        id,
                        usuarioLogado.empresa_id(),
                        EnumStatusAluno.EXCLUIDO
                )
                .orElse(null);

        if (aluno == null) {
            return null;
        }

        return new AlunoResponse(aluno);
    }

    public boolean atualizarStatus(EnumStatusAluno status, Long id) {

        var usuarioLogado = usuarioService.getUsuarioLogado();

        Aluno alunoBanco = alunoRepository
                .findByIdAndEmpresa_IdAndStatusNot(
                        id,
                        usuarioLogado.empresa_id(),
                        EnumStatusAluno.EXCLUIDO
                )
                .orElse(null);

        if (alunoBanco != null) {
            alunoBanco.setStatus(status);
            alunoRepository.save(alunoBanco);
            return true;
        }

        return false;
    }
}
