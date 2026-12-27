package br.com.recurring_Genx.application.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import br.com.recurring_Genx.IntegracaoPostgresTest;
import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import br.com.recurring_Genx.domain.enums.TipoPessoa;

class ClienteServiceTest extends IntegracaoPostgresTest {

    @Autowired
    private ClienteService service;

    private ClienteResult criarFisica(String nome, String documento) {
        return service.criar(new CriarClienteCommand(TipoPessoa.FISICA, nome, documento, null, null, null));
    }

    @Test
    void criaClienteNormalizandoEntradaEConsultaPorIdEDocumento() {
        ClienteResult criado = service.criar(new CriarClienteCommand(TipoPessoa.FISICA,
                "  Maria Silva  ", "123.456.789-01", " maria@exemplo.com ", "  ", "cliente antiga"));

        assertThat(criado.id()).isNotNull();
        assertThat(criado.nome()).isEqualTo("Maria Silva");
        assertThat(criado.documento()).isEqualTo("12345678901");
        assertThat(criado.email()).isEqualTo("maria@exemplo.com");
        assertThat(criado.telefone()).isNull();
        assertThat(criado.ativo()).isTrue();
        assertThat(criado.inativadoEm()).isNull();
        assertThat(criado.criadoEm()).isNotNull();
        assertThat(criado.atualizadoEm()).isNotNull();

        assertThat(service.buscarPorId(criado.id())).isEqualTo(criado);
        assertThat(service.buscarPorDocumento("123.456.789-01")).isEqualTo(criado);
        assertThat(service.buscarPorDocumento("12345678901")).isEqualTo(criado);
    }

    @Test
    void aceitaCnpjAlfanumericoComMascara() {
        ClienteResult criado = service.criar(new CriarClienteCommand(TipoPessoa.JURIDICA,
                "Empresa X", "12.abc.345/01de-35", null, null, null));

        assertThat(criado.documento()).isEqualTo("12ABC34501DE35");
        assertThat(service.buscarPorDocumento("12ABC34501DE35").id()).isEqualTo(criado.id());
    }

    @Test
    void consultaInexistenteLancaRecursoNaoEncontrado() {
        assertThatThrownBy(() -> service.buscarPorId(999_999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.buscarPorDocumento("00000000000"))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.buscarPorDocumento("   "))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void documentoDuplicadoViraViolacaoDeUnicidade() {
        criarFisica("Maria", "12345678901");

        assertThatThrownBy(() -> criarFisica("Outra Maria", "123.456.789-01"))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.UNICIDADE);
                    assertThat(e.getRestricao()).isEqualTo("uk_cliente_documento");
                    assertThat(e.getMessage()).isEqualTo("Já existe um cliente com este documento.");
                    assertThat(e).hasRootCauseInstanceOf(PSQLException.class);
                });
        assertThat(jdbc.queryForObject("SELECT count(*) FROM cliente", Integer.class)).isEqualTo(1);
    }

    @Test
    void documentoIncompativelComTipoPessoaViraViolacaoDeCheck() {
        assertThatThrownBy(() -> criarFisica("Maria", "12345678901234"))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
                    assertThat(e.getRestricao()).isEqualTo("ck_cliente_documento");
                });
    }

    @Test
    void nomeEmBrancoETipoAusenteSaoRecusadosPeloBanco() {
        assertThatThrownBy(() -> criarFisica("   ", null))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.VALIDACAO);
                    assertThat(e.getRestricao()).isEqualTo("ck_cliente_nome");
                });
        assertThatThrownBy(() -> service.criar(new CriarClienteCommand(null, "Maria", null, null, null, null)))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.OBRIGATORIO));
    }

    @Test
    void pesquisaPorNomeComPaginacaoEOrdenacaoPadrao() {
        criarFisica("Maria Eduarda", null);
        criarFisica("ana maria", null);
        criarFisica("Mariana", null);
        criarFisica("Rosa MARIA", null);
        criarFisica("José", null);
        criarFisica("Pedro", null);

        Page<ClienteResult> primeira = service.pesquisar(" maria ", PageRequest.of(0, 3));
        assertThat(primeira.getTotalElements()).isEqualTo(4);
        assertThat(primeira.getTotalPages()).isEqualTo(2);
        assertThat(primeira.getContent()).extracting(ClienteResult::nome)
                .containsExactly("Maria Eduarda", "Mariana", "Rosa MARIA");

        Page<ClienteResult> segunda = service.pesquisar("maria", PageRequest.of(1, 3));
        assertThat(segunda.getContent()).extracting(ClienteResult::nome).containsExactly("ana maria");

        Page<ClienteResult> porNomeDesc = service.pesquisar("maria",
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "nome")));
        assertThat(porNomeDesc.getContent()).first().extracting(ClienteResult::nome).isEqualTo("ana maria");

        assertThat(service.pesquisar(null, PageRequest.of(0, 10)).getTotalElements()).isEqualTo(6);
        assertThat(service.pesquisar("", PageRequest.of(0, 10)).getTotalElements()).isEqualTo(6);
        // Curingas digitados pelo usuario sao tratados como texto.
        assertThat(service.pesquisar("%", PageRequest.of(0, 10)).getTotalElements()).isZero();
    }

    @Test
    void atualizaDadosCadastrais() {
        ClienteResult criado = criarFisica("Maria", "12345678901");

        ClienteResult atualizado = service.atualizar(new AtualizarClienteCommand(criado.id(),
                TipoPessoa.JURIDICA, " Maria LTDA ", "11.222.333/0001-81", "contato@maria.com",
                "(11) 99999-0000", null));

        assertThat(atualizado.nome()).isEqualTo("Maria LTDA");
        assertThat(atualizado.tipoPessoa()).isEqualTo(TipoPessoa.JURIDICA);
        assertThat(atualizado.documento()).isEqualTo("11222333000181");
        assertThat(atualizado.telefone()).isEqualTo("(11) 99999-0000");
        assertThat(atualizado.criadoEm()).isEqualTo(criado.criadoEm());
        assertThat(atualizado.atualizadoEm()).isAfter(criado.atualizadoEm());
        assertThat(service.buscarPorId(criado.id())).isEqualTo(atualizado);
    }

    @Test
    void atualizacaoComDocumentoDeOutroClienteEhRecusadaSemAlterarNada() {
        criarFisica("Maria", "12345678901");
        ClienteResult joao = criarFisica("Joao", "10987654321");

        assertThatThrownBy(() -> service.atualizar(new AtualizarClienteCommand(joao.id(),
                TipoPessoa.FISICA, "Joao", "12345678901", null, null, null)))
                .isInstanceOfSatisfying(ViolacaoIntegridadeException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(TipoViolacaoIntegridade.UNICIDADE));
        assertThat(service.buscarPorId(joao.id()).documento()).isEqualTo("10987654321");
    }

    @Test
    void atualizarClienteInexistenteLancaRecursoNaoEncontrado() {
        assertThatThrownBy(() -> service.atualizar(new AtualizarClienteCommand(999_999L,
                TipoPessoa.FISICA, "X", null, null, null, null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void inativaEReativaMantendoAsDatasCoerentes() {
        ClienteResult criado = criarFisica("Maria", null);

        ClienteResult inativo = service.inativar(criado.id());
        assertThat(inativo.ativo()).isFalse();
        assertThat(inativo.inativadoEm()).isNotNull();

        // Repetir nao altera a data. (A data nasce em Java com nanossegundos e o
        // PostgreSQL guarda microssegundos, por isso a comparacao com tolerancia.)
        ClienteResult inativoDeNovo = service.inativar(criado.id());
        assertThat(inativoDeNovo.inativadoEm().toInstant())
                .isCloseTo(inativo.inativadoEm().toInstant(), within(1, ChronoUnit.MICROS));

        ClienteResult ativo = service.ativar(criado.id());
        assertThat(ativo.ativo()).isTrue();
        assertThat(ativo.inativadoEm()).isNull();

        assertThat(jdbc.queryForObject("SELECT ativo FROM cliente WHERE id = ?", Boolean.class, criado.id()))
                .isTrue();
    }

    @Test
    void pesquisaPorParteDoDocumentoComOuSemMascara() {
        ClienteResult ana = criarFisica("Ana", "11144477735");
        ClienteResult loja = criarFisica("Loja 444", "52998224725");

        assertThat(service.pesquisar("111.444.777-35", PageRequest.of(0, 10)).getContent())
                .extracting(ClienteResult::id).containsExactly(ana.id());
        assertThat(service.pesquisar("444", PageRequest.of(0, 10)).getContent())
                .extracting(ClienteResult::id).containsExactly(ana.id(), loja.id());
        assertThat(service.pesquisar("-", PageRequest.of(0, 10)).getContent()).isEmpty();
    }
}
