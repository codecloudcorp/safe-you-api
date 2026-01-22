package br.com.safeyou.backend.service;

import br.com.safeyou.backend.dto.ChartDataDTO;
import br.com.safeyou.backend.dto.EmbaixadorDashboardDTO;
import br.com.safeyou.backend.dto.UpdateEmbaixadorDTO;
import br.com.safeyou.backend.enums.UserRole;
import br.com.safeyou.backend.model.EmbaixadorProfile;
import br.com.safeyou.backend.model.User;
import br.com.safeyou.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EmbaixadorService {

    private final UserRepository userRepository;

    public EmbaixadorDashboardDTO getDashboardData(User user, String periodo) {
        if (!user.getRoles().contains(UserRole.EMBAIXADOR)) {
            throw new RuntimeException("Acesso negado: Usuário não é embaixadora.");
        }

        EmbaixadorProfile profile = user.getEmbaixadorProfile();
        if (profile == null) throw new RuntimeException("Perfil não encontrado.");

        int vendas = profile.getTotalVendas();
        String nivel = profile.getNivel() != null ? profile.getNivel().name() : "INICIANTE";
        
        BigDecimal disponivel = profile.getSaldoDisponivelSaque() != null ? profile.getSaldoDisponivelSaque() : BigDecimal.ZERO;
        BigDecimal totalGanho = profile.getSaldoTotalLucro() != null ? profile.getSaldoTotalLucro() : BigDecimal.ZERO;
        BigDecimal comissaoPendente = BigDecimal.ZERO; 

        // Gera gráfico (zerado ou com dados)
        List<ChartDataDTO> grafico = gerarGraficoPorPeriodo(periodo, vendas);

        return new EmbaixadorDashboardDTO(
            nivel,
            vendas,
            calcularMetaProximoNivel(vendas), 
            comissaoPendente, 
            disponivel, 
            totalGanho, 
            profile.getChavePix(),
            profile.getCodigoAfiliado(),
            "https://safeyou.com.br/convite/" + profile.getCodigoAfiliado(),
            grafico
        );
    }

    private List<ChartDataDTO> gerarGraficoPorPeriodo(String periodo, int totalVendas) {
        List<ChartDataDTO> lista = new ArrayList<>();
        
        // Se a venda for 0, ou se quisermos simular a estrutura vazia:
        if (totalVendas == 0) {
            if ("ANO".equalsIgnoreCase(periodo) || "ANO_PASSADO".equalsIgnoreCase(periodo)) {
                String[] meses = {"Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez"};
                for (String mes : meses) {
                    lista.add(new ChartDataDTO(mes, BigDecimal.ZERO));
                }
            } else if ("DIA".equalsIgnoreCase(periodo)) {
                lista.add(new ChartDataDTO("00h", BigDecimal.ZERO));
                lista.add(new ChartDataDTO("06h", BigDecimal.ZERO));
                lista.add(new ChartDataDTO("12h", BigDecimal.ZERO));
                lista.add(new ChartDataDTO("18h", BigDecimal.ZERO));
                lista.add(new ChartDataDTO("23h", BigDecimal.ZERO));
            } else if ("SEMANA".equalsIgnoreCase(periodo)) {
                String[] dias = {"Seg", "Ter", "Qua", "Qui", "Sex", "Sab", "Dom"};
                for (String dia : dias) {
                    lista.add(new ChartDataDTO(dia, BigDecimal.ZERO));
                }
            } else { // MES
                lista.add(new ChartDataDTO("Sem 1", BigDecimal.ZERO));
                lista.add(new ChartDataDTO("Sem 2", BigDecimal.ZERO));
                lista.add(new ChartDataDTO("Sem 3", BigDecimal.ZERO));
                lista.add(new ChartDataDTO("Sem 4", BigDecimal.ZERO));
            }
            return lista;
        }

        // Lógica simulada para quando TEM vendas (aqui você conectaria no banco real de transações)
        // Mantendo simples para o exemplo, retornando o mesmo esqueleto mas com valor fictício
        return gerarGraficoPorPeriodo(periodo, 0); // Retorna zerado por enquanto até ter tabela de transações
    }

    @Transactional
    public void updateConfig(User user, UpdateEmbaixadorDTO data) {
        EmbaixadorProfile profile = user.getEmbaixadorProfile();
        if (data.codigoAfiliado() != null && !data.codigoAfiliado().isEmpty()) {
            profile.setCodigoAfiliado(data.codigoAfiliado().toUpperCase());
        }
        if (data.chavePix() != null && !data.chavePix().isEmpty()) {
            profile.setChavePix(data.chavePix());
        }
        userRepository.save(user);
    }

    private int calcularMetaProximoNivel(int vendas) {
        if (vendas >= 50) return 100;
        if (vendas >= 10) return 50;
        return 10;
    }
}