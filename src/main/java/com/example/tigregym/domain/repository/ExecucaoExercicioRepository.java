package com.example.tigregym.domain.repository;

import com.example.tigregym.domain.entities.ExecucaoExercicio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExecucaoExercicioRepository extends JpaRepository<ExecucaoExercicio, Long> {
    List<ExecucaoExercicio> findByAluno_IdAndDataExecucao(Long alunoId, LocalDate data);
    List<ExecucaoExercicio> findByAluno_IdOrderByDataExecucaoDesc(Long alunoId);
    Optional<ExecucaoExercicio> findByAluno_IdAndItemTreinoIdAndDataExecucao(
            Long alunoId, Long itemTreinoId, LocalDate data);
}
