package br.com.recurring_Genx;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.recurring_Genx.application.comissao.ComissaoResult;
import br.com.recurring_Genx.application.venda.CriarVendaCommand;
import br.com.recurring_Genx.application.venda.FecharVendaCommand;
import br.com.recurring_Genx.application.venda.VendaService;

/**
 * Base dos testes de negociacao, venda e comissao, num PostgreSQL proprio.
 *
 * <p>Por que nao reaproveitar {@link IntegracaoPostgresTest}: venda, comissao e
 * parcela_comissao nao aceitam DELETE nem TRUNCATE (triggers de preservacao), entao
 * nao ha como limpa-las entre testes, e suas FKs impediriam a limpeza de cliente e
 * produto feita naquela base. Testes com rollback tambem nao servem: a soma e a
 * numeracao das parcelas sao conferidas por triggers diferidos, que so rodam no COMMIT,
 * e o PostgreSQL aborta a transacao no primeiro erro.
 *
 * <p>Estrategia: a propriedade abaixo torna a configuracao do contexto diferente da
 * outra base, entao o Spring cria um segundo contexto e, com ele, um segundo container
 * descartavel. Aqui os testes confirmam as escritas de verdade (como em producao) e
 * nada e apagado; cada teste cria os proprios cliente, produto e regras e so faz
 * asserts sobre eles. Nenhuma constraint ou trigger e desativada.
 */
@SpringBootTest(properties = "recurring-genx.teste.banco=comercial")
@Import(TestcontainersConfiguration.class)
public abstract class IntegracaoComercialTest {

    private static final AtomicInteger SEQUENCIA = new AtomicInteger();

    protected static final LocalDate INICIO_2026 = LocalDate.parse("2026-01-01");

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    private VendaService vendaService;

    protected Long novoCliente() {
        return jdbc.queryForObject("INSERT INTO cliente (tipo_pessoa, nome) VALUES ('FISICA', ?) RETURNING id",
                Long.class, "Cliente " + SEQUENCIA.incrementAndGet());
    }

    protected Long novoProduto(String modeloCobranca) {
        Long categoria = jdbc.queryForObject("INSERT INTO categoria (nome) VALUES (?) RETURNING id", Long.class,
                "Categoria " + UUID.randomUUID());
        return jdbc.queryForObject("""
                INSERT INTO produto (categoria_id, nome, modelo_cobranca) VALUES (?, ?, ?) RETURNING id
                """, Long.class, categoria, "Produto " + SEQUENCIA.incrementAndGet(), modeloCobranca);
    }

    protected Long novaRegra(Long produtoId, String baseCalculo, String tipoCalculo, String percentual,
            String valorFixo, int parcelas, LocalDate inicio, LocalDate fim, boolean ativo) {
        return jdbc.queryForObject("""
                INSERT INTO regra_comissao (produto_id, nome, base_calculo, tipo_calculo, percentual, valor_fixo,
                                            quantidade_parcelas, vigencia_inicio, vigencia_fim, ativo)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, produtoId, "Regra " + SEQUENCIA.incrementAndGet(), baseCalculo, tipoCalculo,
                percentual == null ? null : new BigDecimal(percentual),
                valorFixo == null ? null : new BigDecimal(valorFixo),
                parcelas, inicio, fim, ativo);
    }

    /** Regra PERCENTUAL sobre a mensalidade, vigente desde 2026-01-01, sem fim. */
    protected Long regraPercentualMensalidade(Long produtoId, String percentual, int parcelas) {
        return novaRegra(produtoId, "MENSALIDADE", "PERCENTUAL", percentual, null, parcelas, INICIO_2026, null, true);
    }

    /** Venda EM_NEGOCIACAO inserida direto no banco (para cenarios que nao passam pelo service). */
    protected Long vendaEmNegociacao(Long clienteId, Long produtoId, String unico, String adesao,
            String mensalidade) {
        return jdbc.queryForObject("""
                INSERT INTO venda (cliente_id, produto_id, valor_unico, valor_adesao, valor_mensalidade)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """, Long.class, clienteId, produtoId,
                unico == null ? null : new BigDecimal(unico),
                adesao == null ? null : new BigDecimal(adesao),
                mensalidade == null ? null : new BigDecimal(mensalidade));
    }

    /**
     * Venda FECHADA sem comissao, gravada direto no banco: representa dados anteriores
     * ao service (que sempre gera a comissao no fechamento). O banco aceita esse estado.
     */
    protected Long vendaFechadaSemComissao(Long clienteId, Long produtoId, String unico, String adesao,
            String mensalidade, LocalDate dataVenda) {
        Long id = vendaEmNegociacao(clienteId, produtoId, unico, adesao, mensalidade);
        jdbc.update("UPDATE venda SET status = 'FECHADA', data_venda = ?, data_fechamento = ? WHERE id = ?",
                dataVenda, dataVenda, id);
        return id;
    }

    protected String statusVenda(Long vendaId) {
        return jdbc.queryForObject("SELECT status FROM venda WHERE id = ?", String.class, vendaId);
    }

    protected int comissoesDaVenda(Long vendaId) {
        return jdbc.queryForObject("SELECT count(*) FROM comissao WHERE venda_id = ?", Integer.class, vendaId);
    }

    /**
     * Comissao ATIVA de uma venda nova, fechada pelo service: produto RECORRENTE, regra
     * PERCENTUAL sobre a mensalidade, venda em 2026-03-10.
     */
    protected ComissaoResult comissaoFechada(String mensalidade, String percentual, int parcelas) {
        Long cliente = novoCliente();
        Long produto = novoProduto("RECORRENTE");
        regraPercentualMensalidade(produto, percentual, parcelas);
        Long venda = vendaService.criar(new CriarVendaCommand(cliente, produto, null, null, null,
                new BigDecimal(mensalidade), null)).id();
        LocalDate dia = LocalDate.parse("2026-03-10");
        return vendaService.fechar(new FecharVendaCommand(venda, dia, dia)).comissao();
    }

    /**
     * Espera ate que {@code quantidade} conexoes deste banco estejam paradas aguardando
     * um lock. Prova, sem depender de sleep, que uma transacao foi bloqueada por outra.
     */
    protected void aguardarTransacoesBloqueadas(int quantidade) throws InterruptedException {
        long limite = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < limite) {
            Integer bloqueadas = jdbc.queryForObject("""
                    SELECT count(*) FROM pg_stat_activity
                     WHERE datname = current_database() AND wait_event_type = 'Lock'
                    """, Integer.class);
            if (bloqueadas != null && bloqueadas >= quantidade) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("Nenhuma transacao ficou aguardando lock em 10 s");
    }
}
