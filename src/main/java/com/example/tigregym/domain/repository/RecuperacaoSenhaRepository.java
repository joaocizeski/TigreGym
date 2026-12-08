package com.example.tigregym.domain.repository;

import com.example.tigregym.domain.entities.RecuperacaoSenha;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RecuperacaoSenhaRepository extends JpaRepository<RecuperacaoSenha, Long> {
    Optional<RecuperacaoSenha> findByTokenHashAndUtilizadoFalse(String tokenHash);
    Optional<RecuperacaoSenha> findFirstByUsuario_IdOrderByCriadoEmDesc(Long usuarioId);
}
