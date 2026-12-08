package com.example.tigregym.presentation;

import com.example.tigregym.application.DTOs.FichaAlunoResponse;
import com.example.tigregym.application.DTOs.HistoricoDiaResponse;
import com.example.tigregym.application.services.PortalAlunoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/portal-aluno")
@Tag(name = "Portal do aluno", description = "Treinos e progresso do aluno autenticado")
public class PortalAlunoController {
    @Autowired private PortalAlunoService portalAlunoService;

    @GetMapping("/treinos")
    @Operation(summary = "Meus treinos", description = "Retorna somente as fichas atribuídas ao aluno do token JWT.")
    public ResponseEntity<List<FichaAlunoResponse>> meusTreinos() {
        return ResponseEntity.ok(portalAlunoService.meusTreinos());
    }

    @GetMapping("/concluidos")
    @Operation(summary = "Exercícios concluídos hoje", description = "Retorna os IDs dos exercícios marcados pelo próprio aluno.")
    public ResponseEntity<List<Long>> concluidos() {
        return ResponseEntity.ok(portalAlunoService.concluidosHoje());
    }

    @GetMapping("/historico")
    @Operation(summary = "Histórico de atividades", description = "Retorna quantos exercícios foram concluídos por dia.")
    public ResponseEntity<List<HistoricoDiaResponse>> historico() {
        return ResponseEntity.ok(portalAlunoService.historico());
    }

    @PostMapping("/exercicios/{id}/concluir")
    @Operation(summary = "Marcar exercício como feito", description = "Registra a conclusão do exercício para o aluno autenticado.")
    public ResponseEntity<Void> concluir(@PathVariable Long id) {
        portalAlunoService.concluir(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/exercicios/{id}/concluir")
    @Operation(summary = "Desmarcar exercício", description = "Desfaz uma marcação feita hoje pelo aluno autenticado.")
    public ResponseEntity<Void> desfazer(@PathVariable Long id) {
        portalAlunoService.desfazer(id);
        return ResponseEntity.ok().build();
    }
}
