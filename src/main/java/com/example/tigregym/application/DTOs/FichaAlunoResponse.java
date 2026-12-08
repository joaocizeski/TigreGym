package com.example.tigregym.application.DTOs;

import com.example.tigregym.domain.entities.*;
import java.util.Comparator;
import java.util.List;

public record FichaAlunoResponse(Long id, String nome, String objetivo,
                                 List<TreinoResponse.DivisaoResponse> divisoes) {
    public FichaAlunoResponse(Treino treino) {
        this(treino.getId(), treino.getNome(), treino.getObjetivo(),
                treino.getDivisoes().stream()
                        .sorted(Comparator.comparingInt(DivisaoTreino::getOrdem))
                        .map(TreinoResponse.DivisaoResponse::new).toList());
    }
}
