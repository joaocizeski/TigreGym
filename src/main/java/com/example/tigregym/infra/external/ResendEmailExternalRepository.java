package com.example.tigregym.infra.external;

import com.example.tigregym.domain.interfaces.IEmailExternalRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class ResendEmailExternalRepository implements IEmailExternalRepository {

    @Value("${RESEND_API_KEY:}")
    private String apiKey;

    @Value("${RESEND_FROM:}")
    private String remetente;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    @Override
    public boolean configurado() {
        return apiKey != null && !apiKey.isBlank()
                && remetente != null && !remetente.isBlank();
    }

    // Integracao externa no mesmo padrao de HttpClient usado no ViaCEP.
    @Override
    public void enviarEmail(String destinatario, String assunto, String texto) {
        if (!configurado()) {
            throw new IllegalStateException("O serviço de e-mail ainda não foi configurado.");
        }
        try {
            String json = objectMapper.writeValueAsString(Map.of(
                    "from", remetente,
                    "to", List.of(destinatario),
                    "subject", assunto,
                    "text", texto
            ));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.resend.com/emails"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> resposta = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
                throw new IllegalStateException("Falha no envio do e-mail (HTTP " + resposta.statusCode() + ").");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Envio de e-mail interrompido.", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Não foi possível conectar ao serviço de e-mail.", e);
        }
    }
}
