package com.example.tigregym.domain.repository;

import com.example.tigregym.domain.entities.Token;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TokenRepository extends JpaRepository<Token, Long> {

    Optional<Token> findFirstByTokenOrderByIdDesc(String token);

    @Modifying
    @Query("update Token t set t.ativo = false where t.usuario.id = :usuarioId")
    void invalidarPorUsuario(@Param("usuarioId") Long usuarioId);
}
