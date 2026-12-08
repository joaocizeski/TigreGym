package com.example.tigregym.application.services;

import com.example.tigregym.application.DTOs.*;
import com.example.tigregym.application.interfaces.IUsuarioService;
import com.example.tigregym.domain.entities.*;
import com.example.tigregym.domain.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
@Transactional
public class PortalAlunoService {
    @Autowired private IUsuarioService usuarioService;
    @Autowired private AlunoRepository alunoRepository;
    @Autowired private TreinoRepository treinoRepository;
    @Autowired private ItemTreinoRepository itemTreinoRepository;
    @Autowired private ExecucaoExercicioRepository execucaoRepository;

    private LocalDate hoje() {
        return LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    }

    // O aluno e identificado exclusivamente pelo JWT, nunca por um ID enviado na URL.
    private Aluno alunoLogado() {
        var usuario = usuarioService.getUsuarioLogado();
        boolean ehAluno = usuario.authorities().stream()
                .anyMatch(a -> "ROLE_ALUNO".equals(a.getAuthority()));
        if (!ehAluno || usuario.alunoId() == null) {
            throw new AccessDeniedException("Acesso restrito ao aluno.");
        }
        return alunoRepository.findByIdAndEmpresa_IdAndStatusNot(
                    usuario.alunoId(), usuario.empresa_id(), EnumStatusAluno.EXCLUIDO)
                .filter(a -> a.getStatus() == EnumStatusAluno.ATIVO)
                .orElseThrow(() -> new AccessDeniedException("Aluno sem acesso ativo."));
    }

    @Transactional(readOnly = true)
    public List<FichaAlunoResponse> meusTreinos() {
        Aluno aluno = alunoLogado();
        return treinoRepository.findDistinctByEmpresa_IdAndAlunos_IdAndStatus(
                        aluno.getEmpresa().getId(), aluno.getId(), EnumStatusTreino.ATIVO)
                .stream().map(FichaAlunoResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public List<Long> concluidosHoje() {
        Aluno aluno = alunoLogado();
        return execucaoRepository.findByAluno_IdAndDataExecucao(aluno.getId(), hoje())
                .stream().map(ExecucaoExercicio::getItemTreinoId).toList();
    }

    @Transactional(readOnly = true)
    public List<HistoricoDiaResponse> historico() {
        Aluno aluno = alunoLogado();
        Map<LocalDate, Long> totalPorDia = new TreeMap<>(Comparator.reverseOrder());
        for (ExecucaoExercicio registro : execucaoRepository.findByAluno_IdOrderByDataExecucaoDesc(aluno.getId())) {
            totalPorDia.merge(registro.getDataExecucao(), 1L, Long::sum);
        }
        return totalPorDia.entrySet().stream()
                .map(e -> new HistoricoDiaResponse(e.getKey(), e.getValue()))
                .toList();
    }

    private ItemTreino itemAutorizado(Aluno aluno, Long itemId) {
        ItemTreino item = itemTreinoRepository.findById(itemId)
                .orElseThrow(() -> new NoSuchElementException("Exercício não encontrado."));
        Treino treino = item.getDivisao().getTreino();
        if (treino.getStatus() != EnumStatusTreino.ATIVO ||
                !treino.getEmpresa().getId().equals(aluno.getEmpresa().getId()) ||
                treino.getAlunos().stream().noneMatch(a -> a.getId().equals(aluno.getId()))) {
            throw new AccessDeniedException("Este exercício não pertence aos seus treinos.");
        }
        return item;
    }

    public void concluir(Long itemId) {
        Aluno aluno = alunoLogado();
        ItemTreino item = itemAutorizado(aluno, itemId);
        if (execucaoRepository.findByAluno_IdAndItemTreinoIdAndDataExecucao(
                aluno.getId(), itemId, hoje()).isPresent()) return;

        ExecucaoExercicio execucao = new ExecucaoExercicio();
        execucao.setAluno(aluno);
        execucao.setItemTreinoId(itemId);
        execucao.setDataExecucao(hoje());
        execucao.setTreinoNome(item.getDivisao().getTreino().getNome());
        execucao.setExercicioNome(item.getExercicio().getNome());
        execucaoRepository.save(execucao);
    }

    public void desfazer(Long itemId) {
        Aluno aluno = alunoLogado();
        itemAutorizado(aluno, itemId);
        execucaoRepository.findByAluno_IdAndItemTreinoIdAndDataExecucao(
                aluno.getId(), itemId, hoje()).ifPresent(execucaoRepository::delete);
    }
}
