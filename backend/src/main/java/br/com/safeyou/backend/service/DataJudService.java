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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
@Slf4j
@RequiredArgsConstructor
public class DataJudService {

    @Value("${datajud.api.key}")
    private String apiKey;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final ConsultaHistoricoRepository historicoRepository;
    private final UserRepository userRepository;

    // Aumentei o pool de threads para 100 para aguentar a carga de todos os tribunais novos
    private final ExecutorService executorService = Executors.newFixedThreadPool(100);

    // --- LISTA MASSIVA DE TRIBUNAIS (Estaduais, Federais, Superiores, Trabalho, Eleitoral, Militar) ---
    private static final Map<String, String> TRIBUNAIS_URLS = new LinkedHashMap<>();
    
    static {
        // 1. Tribunais Superiores
        TRIBUNAIS_URLS.put("TST", "https://api-publica.datajud.cnj.jus.br/api_publica_tst/_search");
        TRIBUNAIS_URLS.put("TSE", "https://api-publica.datajud.cnj.jus.br/api_publica_tse/_search");
        TRIBUNAIS_URLS.put("STJ", "https://api-publica.datajud.cnj.jus.br/api_publica_stj/_search");
        TRIBUNAIS_URLS.put("STM", "https://api-publica.datajud.cnj.jus.br/api_publica_stm/_search");

        // 2. Justiça Federal (TRFs)
        TRIBUNAIS_URLS.put("TRF1", "https://api-publica.datajud.cnj.jus.br/api_publica_trf1/_search");
        TRIBUNAIS_URLS.put("TRF2", "https://api-publica.datajud.cnj.jus.br/api_publica_trf2/_search");
        TRIBUNAIS_URLS.put("TRF3", "https://api-publica.datajud.cnj.jus.br/api_publica_trf3/_search");
        TRIBUNAIS_URLS.put("TRF4", "https://api-publica.datajud.cnj.jus.br/api_publica_trf4/_search");
        TRIBUNAIS_URLS.put("TRF5", "https://api-publica.datajud.cnj.jus.br/api_publica_trf5/_search");
        TRIBUNAIS_URLS.put("TRF6", "https://api-publica.datajud.cnj.jus.br/api_publica_trf6/_search");

        // 3. Justiça Estadual (TJs)
        TRIBUNAIS_URLS.put("TJAC", "https://api-publica.datajud.cnj.jus.br/api_publica_tjac/_search");
        TRIBUNAIS_URLS.put("TJAL", "https://api-publica.datajud.cnj.jus.br/api_publica_tjal/_search");
        TRIBUNAIS_URLS.put("TJAM", "https://api-publica.datajud.cnj.jus.br/api_publica_tjam/_search");
        TRIBUNAIS_URLS.put("TJAP", "https://api-publica.datajud.cnj.jus.br/api_publica_tjap/_search");
        TRIBUNAIS_URLS.put("TJBA", "https://api-publica.datajud.cnj.jus.br/api_publica_tjba/_search");
        TRIBUNAIS_URLS.put("TJCE", "https://api-publica.datajud.cnj.jus.br/api_publica_tjce/_search");
        TRIBUNAIS_URLS.put("TJDFT", "https://api-publica.datajud.cnj.jus.br/api_publica_tjdft/_search");
        TRIBUNAIS_URLS.put("TJES", "https://api-publica.datajud.cnj.jus.br/api_publica_tjes/_search");
        TRIBUNAIS_URLS.put("TJGO", "https://api-publica.datajud.cnj.jus.br/api_publica_tjgo/_search");
        TRIBUNAIS_URLS.put("TJMA", "https://api-publica.datajud.cnj.jus.br/api_publica_tjma/_search");
        TRIBUNAIS_URLS.put("TJMG", "https://api-publica.datajud.cnj.jus.br/api_publica_tjmg/_search");
        TRIBUNAIS_URLS.put("TJMS", "https://api-publica.datajud.cnj.jus.br/api_publica_tjms/_search");
        TRIBUNAIS_URLS.put("TJMT", "https://api-publica.datajud.cnj.jus.br/api_publica_tjmt/_search");
        TRIBUNAIS_URLS.put("TJPA", "https://api-publica.datajud.cnj.jus.br/api_publica_tjpa/_search");
        TRIBUNAIS_URLS.put("TJPB", "https://api-publica.datajud.cnj.jus.br/api_publica_tjpb/_search");
        TRIBUNAIS_URLS.put("TJPE", "https://api-publica.datajud.cnj.jus.br/api_publica_tjpe/_search");
        TRIBUNAIS_URLS.put("TJPI", "https://api-publica.datajud.cnj.jus.br/api_publica_tjpi/_search");
        TRIBUNAIS_URLS.put("TJPR", "https://api-publica.datajud.cnj.jus.br/api_publica_tjpr/_search");
        TRIBUNAIS_URLS.put("TJRJ", "https://api-publica.datajud.cnj.jus.br/api_publica_tjrj/_search");
        TRIBUNAIS_URLS.put("TJRN", "https://api-publica.datajud.cnj.jus.br/api_publica_tjrn/_search");
        TRIBUNAIS_URLS.put("TJRO", "https://api-publica.datajud.cnj.jus.br/api_publica_tjro/_search");
        TRIBUNAIS_URLS.put("TJRR", "https://api-publica.datajud.cnj.jus.br/api_publica_tjrr/_search");
        TRIBUNAIS_URLS.put("TJRS", "https://api-publica.datajud.cnj.jus.br/api_publica_tjrs/_search");
        TRIBUNAIS_URLS.put("TJSC", "https://api-publica.datajud.cnj.jus.br/api_publica_tjsc/_search");
        TRIBUNAIS_URLS.put("TJSE", "https://api-publica.datajud.cnj.jus.br/api_publica_tjse/_search");
        TRIBUNAIS_URLS.put("TJSP", "https://api-publica.datajud.cnj.jus.br/api_publica_tjsp/_search");
        TRIBUNAIS_URLS.put("TJTO", "https://api-publica.datajud.cnj.jus.br/api_publica_tjto/_search");

        // 4. Justiça do Trabalho (TRTs)
        TRIBUNAIS_URLS.put("TRT1", "https://api-publica.datajud.cnj.jus.br/api_publica_trt1/_search");
        TRIBUNAIS_URLS.put("TRT2", "https://api-publica.datajud.cnj.jus.br/api_publica_trt2/_search");
        TRIBUNAIS_URLS.put("TRT3", "https://api-publica.datajud.cnj.jus.br/api_publica_trt3/_search");
        TRIBUNAIS_URLS.put("TRT4", "https://api-publica.datajud.cnj.jus.br/api_publica_trt4/_search");
        TRIBUNAIS_URLS.put("TRT5", "https://api-publica.datajud.cnj.jus.br/api_publica_trt5/_search");
        TRIBUNAIS_URLS.put("TRT6", "https://api-publica.datajud.cnj.jus.br/api_publica_trt6/_search");
        TRIBUNAIS_URLS.put("TRT7", "https://api-publica.datajud.cnj.jus.br/api_publica_trt7/_search");
        TRIBUNAIS_URLS.put("TRT8", "https://api-publica.datajud.cnj.jus.br/api_publica_trt8/_search");
        TRIBUNAIS_URLS.put("TRT9", "https://api-publica.datajud.cnj.jus.br/api_publica_trt9/_search");
        TRIBUNAIS_URLS.put("TRT10", "https://api-publica.datajud.cnj.jus.br/api_publica_trt10/_search");
        TRIBUNAIS_URLS.put("TRT11", "https://api-publica.datajud.cnj.jus.br/api_publica_trt11/_search");
        TRIBUNAIS_URLS.put("TRT12", "https://api-publica.datajud.cnj.jus.br/api_publica_trt12/_search");
        TRIBUNAIS_URLS.put("TRT13", "https://api-publica.datajud.cnj.jus.br/api_publica_trt13/_search");
        TRIBUNAIS_URLS.put("TRT14", "https://api-publica.datajud.cnj.jus.br/api_publica_trt14/_search");
        TRIBUNAIS_URLS.put("TRT15", "https://api-publica.datajud.cnj.jus.br/api_publica_trt15/_search");
        TRIBUNAIS_URLS.put("TRT16", "https://api-publica.datajud.cnj.jus.br/api_publica_trt16/_search");
        TRIBUNAIS_URLS.put("TRT17", "https://api-publica.datajud.cnj.jus.br/api_publica_trt17/_search");
        TRIBUNAIS_URLS.put("TRT18", "https://api-publica.datajud.cnj.jus.br/api_publica_trt18/_search");
        TRIBUNAIS_URLS.put("TRT19", "https://api-publica.datajud.cnj.jus.br/api_publica_trt19/_search");
        TRIBUNAIS_URLS.put("TRT20", "https://api-publica.datajud.cnj.jus.br/api_publica_trt20/_search");
        TRIBUNAIS_URLS.put("TRT21", "https://api-publica.datajud.cnj.jus.br/api_publica_trt21/_search");
        TRIBUNAIS_URLS.put("TRT22", "https://api-publica.datajud.cnj.jus.br/api_publica_trt22/_search");
        TRIBUNAIS_URLS.put("TRT23", "https://api-publica.datajud.cnj.jus.br/api_publica_trt23/_search");
        TRIBUNAIS_URLS.put("TRT24", "https://api-publica.datajud.cnj.jus.br/api_publica_trt24/_search");

        // 5. Justiça Eleitoral (TREs)
        TRIBUNAIS_URLS.put("TRE-AC", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-ac/_search");
        TRIBUNAIS_URLS.put("TRE-AL", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-al/_search");
        TRIBUNAIS_URLS.put("TRE-AM", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-am/_search");
        TRIBUNAIS_URLS.put("TRE-AP", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-ap/_search");
        TRIBUNAIS_URLS.put("TRE-BA", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-ba/_search");
        TRIBUNAIS_URLS.put("TRE-CE", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-ce/_search");
        TRIBUNAIS_URLS.put("TRE-DFT", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-dft/_search");
        TRIBUNAIS_URLS.put("TRE-ES", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-es/_search");
        TRIBUNAIS_URLS.put("TRE-GO", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-go/_search");
        TRIBUNAIS_URLS.put("TRE-MA", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-ma/_search");
        TRIBUNAIS_URLS.put("TRE-MG", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-mg/_search");
        TRIBUNAIS_URLS.put("TRE-MS", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-ms/_search");
        TRIBUNAIS_URLS.put("TRE-MT", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-mt/_search");
        TRIBUNAIS_URLS.put("TRE-PA", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-pa/_search");
        TRIBUNAIS_URLS.put("TRE-PB", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-pb/_search");
        TRIBUNAIS_URLS.put("TRE-PE", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-pe/_search");
        TRIBUNAIS_URLS.put("TRE-PI", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-pi/_search");
        TRIBUNAIS_URLS.put("TRE-PR", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-pr/_search");
        TRIBUNAIS_URLS.put("TRE-RJ", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-rj/_search");
        TRIBUNAIS_URLS.put("TRE-RN", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-rn/_search");
        TRIBUNAIS_URLS.put("TRE-RO", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-ro/_search");
        TRIBUNAIS_URLS.put("TRE-RR", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-rr/_search");
        TRIBUNAIS_URLS.put("TRE-RS", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-rs/_search");
        TRIBUNAIS_URLS.put("TRE-SC", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-sc/_search");
        TRIBUNAIS_URLS.put("TRE-SE", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-se/_search");
        TRIBUNAIS_URLS.put("TRE-SP", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-sp/_search");
        TRIBUNAIS_URLS.put("TRE-TO", "https://api-publica.datajud.cnj.jus.br/api_publica_tre-to/_search");

        // 6. Justiça Militar (TJMs)
        TRIBUNAIS_URLS.put("TJMMG", "https://api-publica.datajud.cnj.jus.br/api_publica_tjmmg/_search");
        TRIBUNAIS_URLS.put("TJMRS", "https://api-publica.datajud.cnj.jus.br/api_publica_tjmrs/_search");
        TRIBUNAIS_URLS.put("TJMSP", "https://api-publica.datajud.cnj.jus.br/api_publica_tjmsp/_search");
    }

    private static final Set<String> KEYWORDS_ALTO_RISCO = Set.of(
        "violência doméstica", "maria da penha", "feminicídio", "estupro", 
        "homicídio", "ameaça", "lesão corporal", "assédio", "porte ilegal de arma",
        "medida protetiva", "cárcere privado", "tráfico de drogas", "latrocínio", "estelionato", "roubo", 
        "sequestro", "organização criminosa", "lavagem de dinheiro", "corrupção"
    );

    private static final Set<String> KEYWORDS_ATENCAO = Set.of(
        "dano moral", "execução de alimentos", "despejo", "busca e apreensão", 
        "indenização", "inadimplência", "divórcio litigioso", "execução fiscal", "trabalhista"
    );

    public RelatorioJudicialDTO consultarAntecedentes(String termoBusca, boolean isCpf) {
        String queryJson = montarQueryDataJud(termoBusca, isCpf);
        
        Queue<String> processosEncontrados = new ConcurrentLinkedQueue<>();
        
        List<CompletableFuture<Void>> futures = TRIBUNAIS_URLS.entrySet().stream()
            .map(entry -> CompletableFuture.runAsync(() -> {
                consultarTribunalEspecifico(entry.getKey(), entry.getValue(), queryJson, processosEncontrados);
            }, executorService))
            .toList();

        try {
            // Aguarda todas as requisições (pode levar 3 a 5 segundos com tantos tribunais)
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        } catch (Exception e) {
            log.error("Erro no processamento paralelo: {}", e.getMessage());
        }

        RelatorioJudicialDTO relatorio = consolidarRelatorio(processosEncontrados);
        salvarNoHistorico(termoBusca, isCpf, relatorio);

        return relatorio;
    }

    private void consultarTribunalEspecifico(String siglaTribunal, String url, String queryJson, Queue<String> filaResultados) {
        try {
            String responseBody = restClient.post()
                    .uri(url)
                    .header("Authorization", "APIKey " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(queryJson)
                    .retrieve()
                    .body(String.class);

            extrairProcessosDoJson(responseBody, siglaTribunal, filaResultados);
        } catch (Exception e) {
            // Silencioso para não poluir o log, pois é normal tribunais estarem offline
            log.debug("Tribunal {} sem resposta.", siglaTribunal);
        }
    }

    private void extrairProcessosDoJson(String json, String siglaTribunal, Queue<String> filaResultados) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode hits = root.path("hits").path("hits");

            for (JsonNode hit : hits) {
                JsonNode source = hit.path("_source");
                
                String numeroProcesso = source.path("numeroProcesso").asText("N/A");
                String classe = source.path("classe").path("nome").asText("Desconhecida");
                
                List<String> assuntos = new ArrayList<>();
                if (source.has("assuntos")) {
                    source.path("assuntos").forEach(a -> assuntos.add(a.path("nome").asText()));
                }

                String linhaProcesso = String.format("[%s] Processo: %s | Classe: %s | Assuntos: %s", 
                    siglaTribunal, numeroProcesso, classe, String.join(", ", assuntos));
                
                filaResultados.add(linhaProcesso);
            }
        } catch (Exception e) {
            log.warn("Erro ao ler JSON do {}: {}", siglaTribunal, e.getMessage());
        }
    }

    private RelatorioJudicialDTO consolidarRelatorio(Queue<String> processosRaw) {
        List<String> listaDetalhes = new ArrayList<>(processosRaw);

        if (listaDetalhes.isEmpty()) {
            return new RelatorioJudicialDTO(NivelRisco.SEGURO, "Nenhum registro público encontrado nas bases estaduais.", new ArrayList<>());
        }

        NivelRisco riscoCalculado = NivelRisco.SEGURO;

        for (String detalhe : listaDetalhes) {
            String detalheLower = detalhe.toLowerCase();
            
            boolean temAltoRisco = KEYWORDS_ALTO_RISCO.stream().anyMatch(detalheLower::contains);
            boolean temAtencao = KEYWORDS_ATENCAO.stream().anyMatch(detalheLower::contains);

            if (temAltoRisco) {
                riscoCalculado = NivelRisco.ALTO_RISCO;
                break;
            } else if (temAtencao && riscoCalculado != NivelRisco.ALTO_RISCO) {
                riscoCalculado = NivelRisco.ATENCAO_RECOMENDADA;
            }
        }

        String resumo = switch (riscoCalculado) {
            case ALTO_RISCO -> "ALERTA: Foram encontrados registros de natureza criminal ou violência.";
            case ATENCAO_RECOMENDADA -> "ATENÇÃO: Foram encontrados processos cíveis, financeiros ou de família.";
            case SEGURO -> "REGULAR: Apenas processos administrativos ou sem gravidade identificada.";
        };

        return new RelatorioJudicialDTO(riscoCalculado, resumo, listaDetalhes);
    }

    // --- CORREÇÃO IMPLEMENTADA: Busca por PESSOA (envolvidos) em vez de PROCESSO ---
    private String montarQueryDataJud(String termo, boolean isCpf) {
        if(isCpf) {
            String cpfLimpo = termo.replaceAll("\\D", "");
            
            // Monta o CPF formatado (XXX.XXX.XXX-XX) manualmente
            String cpfFormatado = termo;
            if (cpfLimpo.length() == 11) {
                cpfFormatado = String.format("%s.%s.%s-%s", 
                    cpfLimpo.substring(0, 3),
                    cpfLimpo.substring(3, 6),
                    cpfLimpo.substring(6, 9),
                    cpfLimpo.substring(9, 11));
            }

            // --- A MUDANÇA ESTÁ AQUI ---
            // Usamos "query_string" com OR. 
            // Isso diz: "Ache '15343858864' OU '153.438.588-64' em qualquer campo do banco de dados."
            return """
                {
                    "query": {
                        "query_string": {
                            "query": "\\"%s\\" OR \\"%s\\"",
                            "default_operator": "OR"
                        }
                    },
                    "size": 20
                }
            """.formatted(cpfLimpo, cpfFormatado);
        }
        
        // Busca por nome
        return """
            {
                "query": {
                    "match_phrase": {
                        "envolvidos.nome": "%s"
                    }
                },
                "size": 20
            }
        """.formatted(termo);
    }

    public List<ConsultaHistorico> buscarHistoricoUsuarioLogado() {
        try {
            String email = obterEmailUsuarioLogado();
            if (email == null) return List.of();

            return userRepository.findByEmail(email)
                    .map(user -> historicoRepository.findAllByUserIdOrderByDataConsultaDesc(user.getId()))
                    .orElse(List.of());
        } catch (Exception e) {
            log.error("Erro ao buscar histórico: {}", e.getMessage());
            return List.of();
        }
    }

    private void salvarNoHistorico(String termo, boolean isCpf, RelatorioJudicialDTO relatorio) {
        try {
            String email = obterEmailUsuarioLogado();
            if (email == null) return;

            User user = userRepository.findByEmail(email).orElse(null);

            if (user != null) {
                ConsultaHistorico historico = new ConsultaHistorico();
                historico.setUser(user);
                historico.setTermoPesquisado(termo);
                historico.setTipoBusca(isCpf ? "CPF" : "NOME/TELEFONE");
                historico.setRiscoIdentificado(relatorio.risco());
                historico.setResumoResultado(relatorio.resumo());
                
                String jsonDetalhes = objectMapper.writeValueAsString(relatorio.detalhes());
                if (jsonDetalhes.length() > 60000) { 
                     jsonDetalhes = jsonDetalhes.substring(0, 60000) + "...]";
                }
                historico.setDetalhesJson(jsonDetalhes);
                
                historicoRepository.save(historico);
            }
        } catch (Exception e) {
            log.error("Erro ao salvar histórico: {}", e.getMessage());
        }
    }

    private String obterEmailUsuarioLogado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return auth.getName();
    }
}