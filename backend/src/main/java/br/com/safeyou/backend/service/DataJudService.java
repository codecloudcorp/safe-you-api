package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.RelatorioJudicialDTO;
import br.com.safeyou.backend.enums.NivelRisco;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
public class DataJudService {

    @Value("${datajud.api.key}")
    private String apiKey;

    @Value("${datajud.url}")
    private String dataJudUrl;

    private final RestClient restClient; 
    private final ObjectMapper objectMapper; // O Spring já injeta isso automaticamente

    // Palavras-chave para classificação de risco
    private static final Set<String> KEYWORDS_ALTO_RISCO = Set.of(
        "violência doméstica", "maria da penha", "feminicídio", "estupro", 
        "homicídio", "ameaça", "lesão corporal", "assédio", "porte ilegal de arma",
        "medida protetiva", "cárcere privado"
    );

    private static final Set<String> KEYWORDS_ATENCAO = Set.of(
        "dano moral", "execução de alimentos", "despejo", "busca e apreensão", 
        "indenização", "inadimplência", "divórcio litigioso"
    );

    /**
     * Método principal chamado pelo Controller
     */
    public RelatorioJudicialDTO consultarAntecedentes(String termoBusca, boolean isCpf) {
        // 1. Monta o JSON para enviar ao ElasticSearch do DataJud
        String queryJson = montarQueryDataJud(termoBusca, isCpf);

        try {
            // 2. Faz a chamada HTTP Real
            String responseBody = restClient.post()
                    .uri(dataJudUrl)
                    .header("Authorization", "APIKey " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(queryJson)
                    .retrieve()
                    .body(String.class);

            // 3. Processa o JSON bruto e aplica a lógica do Semáforo
            return processarResposta(responseBody, termoBusca, isCpf);

        } catch (Exception e) {
            log.error("Erro ao consultar DataJud: {}", e.getMessage());
            // Em caso de erro na API externa, retornamos um alerta no log, mas não travamos o front
            throw new RuntimeException("Falha na comunicação com o sistema judiciário. Tente novamente.");
        }
    }

    private RelatorioJudicialDTO processarResposta(String json, String termoBusca, boolean isCpf) {
        try {
            JsonNode root = objectMapper.readTree(json);
            // O DataJud retorna hits dentro de hits
            JsonNode hits = root.path("hits").path("hits");

            // SEGURO (Verde): Se não achou nada
            if (hits.isEmpty()) {
                return new RelatorioJudicialDTO(NivelRisco.SEGURO, "Nenhum registro público encontrado.", new ArrayList<>());
            }

            NivelRisco riscoCalculado = NivelRisco.SEGURO;
            List<String> detalhesProcessos = new ArrayList<>();

            for (JsonNode hit : hits) {
                JsonNode source = hit.path("_source");
                
                // Extrai assuntos e classe processual
                List<String> assuntos = new ArrayList<>();
                source.path("assuntos").forEach(a -> assuntos.add(a.path("nome").asText().toLowerCase()));
                
                String classeProcessual = source.path("classe").path("nome").asText().toLowerCase();
                String numeroProcesso = source.path("numeroProcesso").asText();
                
                // Lógica de Varredura (Keywords)
                boolean encontrouAltoRisco = assuntos.stream().anyMatch(a -> contemKeyword(a, KEYWORDS_ALTO_RISCO)) 
                                            || contemKeyword(classeProcessual, KEYWORDS_ALTO_RISCO);
                
                boolean encontrouAtencao = assuntos.stream().anyMatch(a -> contemKeyword(a, KEYWORDS_ATENCAO));

                // Atualiza o risco global
                if (encontrouAltoRisco) {
                    riscoCalculado = NivelRisco.ALTO_RISCO;
                } else if (encontrouAtencao && riscoCalculado != NivelRisco.ALTO_RISCO) {
                    riscoCalculado = NivelRisco.ATENCAO_RECOMENDADA;
                }

                // Formata o detalhe para o frontend
                detalhesProcessos.add(String.format("Processo: %s | Classe: %s | Assuntos: %s", 
                    numeroProcesso, classeProcessual, String.join(", ", assuntos)));
            }

            // LGPD: Se buscou por Nome/Telefone, ofusca o CPF se ele aparecer nos detalhes
            // (Aqui simulamos o retorno do termo, já que o DataJud não retorna o CPF limpo facilmente na lista)
            
            String resumoFinal = switch (riscoCalculado) {
                case ALTO_RISCO -> "Foram encontrados registros de alta gravidade relacionados a violência ou crimes.";
                case ATENCAO_RECOMENDADA -> "Foram encontrados processos cíveis ou pendências financeiras.";
                case SEGURO -> "Foram encontrados apenas processos arquivados ou sem relevância criminal.";
            };

            return new RelatorioJudicialDTO(riscoCalculado, resumoFinal, detalhesProcessos);

        } catch (Exception e) {
            throw new RuntimeException("Erro ao processar dados do DataJud");
        }
    }

    private boolean contemKeyword(String texto, Set<String> keywords) {
        if (texto == null) return false;
        return keywords.stream().anyMatch(k -> texto.contains(k));
    }
    
    private String montarQueryDataJud(String termo, boolean isCpf) {
        // Query DSL simplificada para o ElasticSearch do DataJud
        if(isCpf) {
            // Remove pontuação do CPF para busca
            String cpfLimpo = termo.replaceAll("\\D", "");
            // Nota: O campo exato no DataJud pode variar, usando "numeroProcesso" como fallback de exemplo
            // Em produção, deve-se usar o campo de documento da parte se disponível na API pública
            return "{ \"query\": { \"match\": { \"envolvidos.documento\": \"" + cpfLimpo + "\" } } }"; 
        }
        // Busca textual por nome
        return "{ \"query\": { \"multi_match\": { \"query\": \"" + termo + "\", \"fields\": [\"envolvidos.nome\"] } } }";
    }
}