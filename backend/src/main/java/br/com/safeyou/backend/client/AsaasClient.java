package br.com.safeyou.backend.client;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.math.BigDecimal;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class AsaasClient {

    @Value("${asaas.api.key}")
    private String apiKey;

    @Value("${asaas.url}")
    private String asaasUrl; // ex: https://sandbox.asaas.com/api/v3

    private final RestClient restClient;

    public String fazerPix(String chavePix, BigDecimal valor) {
        // Implementação real da chamada de Transferência Pix do Asaas
        // Endpoint: POST /api/v3/transfers
        Map<String, Object> payload = Map.of(
            "value", valor,
            "bankAccount", Map.of("pixKey", chavePix),
            "operationType", "PIX"
        );

        // Numa implementação real, mapearíamos a resposta para um DTO
        // Aqui simulamos retornando o ID da transação
        var response = restClient.post()
            .uri(asaasUrl + "/transfers")
            .header("access_token", apiKey)
            .body(payload)
            .retrieve()
            .body(Map.class);
        
        if (response != null && response.containsKey("id")) {
            return (String) response.get("id");
        }
        throw new RuntimeException("Erro ao criar transferência Asaas: Resposta inválida");
    }
}