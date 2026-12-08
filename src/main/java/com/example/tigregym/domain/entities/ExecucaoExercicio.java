package com.example.tigregym.domain.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Entity
@Getter @Setter
@Table(name = "execucao_exercicio", uniqueConstraints = @UniqueConstraint(
        columnNames = {"aluno_id", "item_treino_id", "data_execucao"}))
public class ExecucaoExercicio {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_id")
    private Aluno aluno;

    // Guarda o ID e os nomes como historico, mesmo quando a ficha for editada.
    @Column(name = "item_treino_id", nullable = false)
    private Long itemTreinoId;

    @Column(name = "data_execucao", nullable = false)
    private LocalDate dataExecucao;

    @Column(nullable = false)
    private String treinoNome;

    @Column(nullable = false)
    private String exercicioNome;
}
