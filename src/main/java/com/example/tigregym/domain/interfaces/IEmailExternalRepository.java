package com.example.tigregym.domain.interfaces;

public interface IEmailExternalRepository {
    boolean configurado();
    void enviarEmail(String destinatario, String assunto, String texto);
}
