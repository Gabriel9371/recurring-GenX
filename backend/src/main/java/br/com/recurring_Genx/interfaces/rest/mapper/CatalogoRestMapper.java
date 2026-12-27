package br.com.recurring_Genx.interfaces.rest.mapper;

import br.com.recurring_Genx.application.catalogo.CategoriaCommand;
import br.com.recurring_Genx.application.catalogo.CategoriaResult;
import br.com.recurring_Genx.application.catalogo.ProdutoCommand;
import br.com.recurring_Genx.application.catalogo.ProdutoResult;
import br.com.recurring_Genx.application.catalogo.RegraComissaoCommand;
import br.com.recurring_Genx.application.catalogo.RegraComissaoResult;
import br.com.recurring_Genx.interfaces.rest.dto.request.CategoriaRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.ProdutoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.request.RegraComissaoRequest;
import br.com.recurring_Genx.interfaces.rest.dto.response.CategoriaResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.ProdutoResponse;
import br.com.recurring_Genx.interfaces.rest.dto.response.RegraComissaoResponse;

/** Conversao explicita entre os DTOs HTTP do catalogo e a camada de aplicacao. Sem regras. */
public final class CatalogoRestMapper {

    private CatalogoRestMapper() {
    }

    public static CategoriaCommand paraCommand(CategoriaRequest r) {
        return new CategoriaCommand(r.nome(), r.descricao());
    }

    public static ProdutoCommand paraCommand(ProdutoRequest r) {
        return new ProdutoCommand(r.categoriaId(), r.produtoPaiId(), r.nome(), r.descricao(), r.modeloCobranca(),
                r.precoPadraoUnico(), r.precoPadraoAdesao(), r.precoPadraoMensalidade());
    }

    public static RegraComissaoCommand paraCommand(RegraComissaoRequest r) {
        return new RegraComissaoCommand(r.nome(), r.descricao(), r.baseCalculo(), r.tipoCalculo(), r.percentual(),
                r.valorFixo(), r.quantidadeParcelas(), r.vigenciaInicio(), r.vigenciaFim(),
                Boolean.TRUE.equals(r.recorrente()));
    }

    public static CategoriaResponse paraResponse(CategoriaResult r) {
        return new CategoriaResponse(r.id(), r.nome(), r.descricao(), r.ativo());
    }

    public static ProdutoResponse paraResponse(ProdutoResult r) {
        return new ProdutoResponse(r.id(), r.categoriaId(), r.categoriaNome(), r.produtoPaiId(), r.produtoPaiNome(),
                r.nome(), r.descricao(), r.modeloCobranca(), r.precoPadraoUnico(), r.precoPadraoAdesao(),
                r.precoPadraoMensalidade(), r.ativo());
    }

    public static RegraComissaoResponse paraResponse(RegraComissaoResult r) {
        return new RegraComissaoResponse(r.id(), r.produtoId(), r.nome(), r.descricao(), r.baseCalculo(),
                r.tipoCalculo(), r.percentual(), r.valorFixo(), r.quantidadeParcelas(), r.vigenciaInicio(),
                r.vigenciaFim(), r.recorrente(), r.ativo(), r.usada());
    }
}
