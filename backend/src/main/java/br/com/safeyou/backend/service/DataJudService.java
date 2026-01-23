package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.RelatorioJudicialDTO;
import br.com.safeyou.backend.enums.NivelRisco;
import br.com.safeyou.backend.model.ConsultaHistorico;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.repository.ConsultaHistoricoRepository;
import br.com.safeyou.backend.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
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
    private final ObjectMapper objectMapper;
    
    // Injeções novas para salvar o histórico
    private final ConsultaHistoricoRepository historicoRepository;
    private final UserRepository userRepository;

    private static final Set<String> KEYWORDS_ALTO_RISCO = Set.of(
        "violência doméstica", "maria da penha", "feminicídio", "estupro", 
        "homicídio", "ameaça", "lesão corporal", "assédio", "porte ilegal de arma",
        "medida protetiva", "cárcere privado"
    );

    private static final Set<String> KEYWORDS_ATENCAO = Set.of(
        "dano moral", "execução de alimentos", "despejo", "busca e apreensão", 
        "indenização", "inadimplência", "divórcio litigioso"
    );

    public RelatorioJudicialDTO consultarAntecedentes(String termoBusca, boolean isCpf) {
        String queryJson = montarQueryDataJud(termoBusca, isCpf);

        try {
            String responseBody = restClient.post()
                    .uri(dataJudUrl)
                    .header("Authorization", "APIKey " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(queryJson)
                    .retrieve()
                    .body(String.class);

            RelatorioJudicialDTO relatorio = processarResposta(responseBody, termoBusca, isCpf);
            
            // --- SALVAR NO HISTÓRICO ---
            salvarNoHistorico(termoBusca, isCpf, relatorio);
            // ---------------------------

            return relatorio;

        } catch (Exception e) {
            log.error("Erro ao consultar DataJud: {}", e.getMessage());
            throw new RuntimeException("Falha na comunicação com o sistema judiciário. Tente novamente.");
        }
    }

    // Método novo para pegar o histórico do usuário logado
    public List<ConsultaHistorico> buscarHistoricoUsuarioLogado() {
        String emailUsuarioLogado = SecurityContextHolder.getContext().getAuthentication().getName();
        
        // CORREÇÃO: .orElse(null)
        User user = userRepository.findByEmail(emailUsuarioLogado).orElse(null);
        
        if (user != null) {
            return historicoRepository.findAllByUserIdOrderByDataConsultaDesc(user.getId());
        }
        return List.of();
    }

    private void salvarNoHistorico(String termo, boolean isCpf, RelatorioJudicialDTO relatorio) {
        try {
            // Pega o usuário logado do token JWT
            String emailUsuarioLogado = SecurityContextHolder.getContext().getAuthentication().getName();
            
            // CORREÇÃO: .orElse(null)
            User user = userRepository.findByEmail(emailUsuarioLogado).orElse(null);

            if (user != null) {
                ConsultaHistorico historico = new ConsultaHistorico();
                historico.setUser(user);
                historico.setTermoPesquisado(termo);
                historico.setTipoBusca(isCpf ? "CPF" : "NOME/TELEFONE");
                historico.setRiscoIdentificado(relatorio.risco());
                historico.setResumoResultado(relatorio.resumo());
                // Converte a lista de detalhes para uma String única (JSON simples)
                historico.setDetalhesJson(objectMapper.writeValueAsString(relatorio.detalhes()));
                
                historicoRepository.save(historico);
            }
        } catch (Exception e) {
            log.error("Erro ao salvar histórico (não impede a resposta ao usuário): {}", e.getMessage());
        }
    }

    private RelatorioJudicialDTO processarResposta(String json, String termoBusca, boolean isCpf) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode hits = root.path("hits").path("hits");

            if (hits.isEmpty()) {
                return new RelatorioJudicialDTO(NivelRisco.SEGURO, "Nenhum registro público encontrado.", new ArrayList<>());
            }

            NivelRisco riscoCalculado = NivelRisco.SEGURO;
            List<String> detalhesProcessos = new ArrayList<>();

            for (JsonNode hit : hits) {
                JsonNode source = hit.path("_source");
                List<String> assuntos = new ArrayList<>();
                source.path("assuntos").forEach(a -> assuntos.add(a.path("nome").asText().toLowerCase()));
                String classeProcessual = source.path("classe").path("nome").asText().toLowerCase();
                String numeroProcesso = source.path("numeroProcesso").asText();
                
                boolean encontrouAltoRisco = assuntos.stream().anyMatch(a -> contemKeyword(a, KEYWORDS_ALTO_RISCO)) 
                                            || contemKeyword(classeProcessual, KEYWORDS_ALTO_RISCO);
                boolean encontrouAtencao = assuntos.stream().anyMatch(a -> contemKeyword(a, KEYWORDS_ATENCAO));

                if (encontrouAltoRisco) {
                    riscoCalculado = NivelRisco.ALTO_RISCO;
                } else if (encontrouAtencao && riscoCalculado != NivelRisco.ALTO_RISCO) {
                    riscoCalculado = NivelRisco.ATENCAO_RECOMENDADA;
                }

                detalhesProcessos.add(String.format("Processo: %s | Classe: %s | Assuntos: %s", 
                    numeroProcesso, classeProcessual, String.join(", ", assuntos)));
            }
            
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
        if(isCpf) {
            String cpfLimpo = termo.replaceAll("\\D", "");
            return "{ \"query\": { \"match\": { \"envolvidos.documento\": \"" + cpfLimpo + "\" } } }"; 
        }
        return "{ \"query\": { \"multi_match\": { \"query\": \"" + termo + "\", \"fields\": [\"envolvidos.nome\"] } } }";
    }
}