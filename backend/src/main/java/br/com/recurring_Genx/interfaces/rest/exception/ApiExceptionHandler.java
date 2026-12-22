package br.com.recurring_Genx.interfaces.rest.exception;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import br.com.recurring_Genx.application.exception.RecursoNaoEncontradoException;
import br.com.recurring_Genx.application.exception.RegraNegocioException;
import br.com.recurring_Genx.application.exception.TipoViolacaoIntegridade;
import br.com.recurring_Genx.application.exception.ViolacaoIntegridadeException;
import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;

/**
 * Traducao de excecoes em respostas Problem Details ({@code application/problem+json}).
 *
 * <ul>
 * <li>{@link RecursoNaoEncontradoException}: 404.</li>
 * <li>{@link RegraNegocioException}: 409 (operacao recusada pelas regras de negocio).</li>
 * <li>{@link ViolacaoIntegridadeException}: 409; campo obrigatorio ausente: 400.</li>
 * <li>Validacao, JSON invalido, parametros invalidos: 400, com a lista {@code erros}.</li>
 * <li>Qualquer outra falha: 500 com mensagem generica (detalhes so no log).</li>
 * </ul>
 *
 * <p>As mensagens das excecoes de aplicacao ja sao seguras para o usuario (sem SQL);
 * as demais nunca sao repassadas. O nome da constraint violada vai so para o log.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final String MENSAGEM_ERRO_INTERNO =
            "Erro inesperado ao processar a requisicao. Tente novamente; se persistir, contate o suporte.";

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ResponseEntity<ProblemDetail> recursoNaoEncontrado(RecursoNaoEncontradoException e, HttpServletRequest requisicao) {
        return problema(requisicao, HttpStatus.NOT_FOUND, e.getMessage(), CodigoErro.RECURSO_NAO_ENCONTRADO);
    }

    @ExceptionHandler(RegraNegocioException.class)
    ResponseEntity<ProblemDetail> regraNegocio(RegraNegocioException e, HttpServletRequest requisicao) {
        return problema(requisicao, HttpStatus.CONFLICT, e.getMessage(), CodigoErro.REGRA_NEGOCIO);
    }

    @ExceptionHandler(ViolacaoIntegridadeException.class)
    ResponseEntity<ProblemDetail> violacaoIntegridade(ViolacaoIntegridadeException e, HttpServletRequest requisicao) {
        LOG.debug("Violacao de integridade {} (restricao {}): {}", e.getTipo(), e.getRestricao(), e.getMessage());
        HttpStatus status = e.getTipo() == TipoViolacaoIntegridade.OBRIGATORIO
                ? HttpStatus.BAD_REQUEST
                : HttpStatus.CONFLICT;
        return problema(requisicao, status, e.getMessage(), e.getTipo().name());
    }

    /** Erro de banco que o tradutor nao reconhece: nunca repassa a mensagem do PostgreSQL. */
    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ProblemDetail> acessoADados(DataAccessException e, HttpServletRequest requisicao) {
        LOG.error("Erro de acesso a dados nao traduzido em {}", caminho(requisicao), e);
        return problema(requisicao, HttpStatus.INTERNAL_SERVER_ERROR, MENSAGEM_ERRO_INTERNO, CodigoErro.ERRO_INTERNO);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> inesperado(Exception e, HttpServletRequest requisicao) {
        LOG.error("Erro inesperado em {}", caminho(requisicao), e);
        return problema(requisicao, HttpStatus.INTERNAL_SERVER_ERROR, MENSAGEM_ERRO_INTERNO, CodigoErro.ERRO_INTERNO);
    }

    /**
     * Excecoes do Spring MVC (validacao, JSON, parametros, rota, metodo): reescreve
     * titulo e detalhe em portugues, sem os textos internos do framework.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        ProblemDetail problema = body instanceof ProblemDetail existente ? existente : ProblemDetail.forStatus(statusCode);
        problema.setTitle(titulo(statusCode));
        problema.setDetail(detalhe(ex, statusCode));
        problema.setProperty("codigo", codigo(ex, statusCode));
        if (request instanceof ServletWebRequest servlet) {
            problema.setInstance(URI.create(caminho(servlet.getRequest())));
        }
        List<ErroCampo> erros = erros(ex);
        if (!erros.isEmpty()) {
            problema.setProperty("erros", erros);
        }
        if (statusCode.is5xxServerError()) {
            LOG.error("Erro interno no Spring MVC", ex);
        }
        return super.handleExceptionInternal(ex, problema, headers, statusCode, request);
    }

    // ---------------------------------------------------------------- apoio

    private static ResponseEntity<ProblemDetail> problema(HttpServletRequest requisicao, HttpStatus status,
            String detalhe, String codigo) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        if (requisicao != null) {
            problema.setInstance(URI.create(caminho(requisicao)));
        }
        problema.setTitle(titulo(status));
        problema.setProperty("codigo", codigo);
        return ResponseEntity.status(status).body(problema);
    }

    /** Caminho da requisicao (sem host nem query string), usado como {@code instance}. */
    private static String caminho(HttpServletRequest requisicao) {
        return requisicao == null ? "" : requisicao.getRequestURI();
    }

    private static String titulo(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Requisicao invalida";
            case 404 -> "Recurso nao encontrado";
            case 405 -> "Metodo nao permitido";
            case 406 -> "Formato de resposta nao suportado";
            case 409 -> "Conflito";
            case 415 -> "Tipo de conteudo nao suportado";
            case 500 -> "Erro interno";
            default -> {
                HttpStatus conhecido = HttpStatus.resolve(status.value());
                yield conhecido != null ? conhecido.getReasonPhrase() : "Erro";
            }
        };
    }

    private static String codigo(Exception ex, HttpStatusCode status) {
        if (ex instanceof MethodArgumentNotValidException || ex instanceof HandlerMethodValidationException) {
            return CodigoErro.DADOS_INVALIDOS;
        }
        if (status.value() == 404) {
            return CodigoErro.RECURSO_NAO_ENCONTRADO;
        }
        return status.is5xxServerError() ? CodigoErro.ERRO_INTERNO : CodigoErro.REQUISICAO_INVALIDA;
    }

    private static String detalhe(Exception ex, HttpStatusCode status) {
        if (ex instanceof MethodArgumentNotValidException || ex instanceof HandlerMethodValidationException) {
            return "Um ou mais campos sao invalidos";
        }
        if (ex instanceof HttpMessageNotReadableException leitura) {
            String campo = campoDoJson(leitura);
            return campo != null
                    ? "Valor invalido para o campo '" + campo + "'"
                    : "Corpo da requisicao ausente ou com JSON invalido";
        }
        if (ex instanceof MethodArgumentTypeMismatchException tipo) {
            return "Valor invalido para o parametro '" + tipo.getName() + "'";
        }
        if (ex instanceof TypeMismatchException tipo) {
            return "Valor invalido para '" + tipo.getPropertyName() + "'";
        }
        if (ex instanceof MissingServletRequestParameterException ausente) {
            return "Parametro obrigatorio ausente: '" + ausente.getParameterName() + "'";
        }
        if (ex instanceof NoResourceFoundException) {
            return "Endereco nao encontrado";
        }
        if (ex instanceof HttpRequestMethodNotSupportedException metodo) {
            return "Metodo " + metodo.getMethod() + " nao suportado neste endereco";
        }
        if (ex instanceof HttpMediaTypeNotSupportedException) {
            return "Tipo de conteudo nao suportado: envie application/json";
        }
        return status.is5xxServerError() ? MENSAGEM_ERRO_INTERNO : titulo(status);
    }

    /** Caminho do campo que o Jackson nao conseguiu ler (ex.: "status", "parcelas[0].valor"). */
    private static String campoDoJson(HttpMessageNotReadableException ex) {
        Throwable causa = ex.getCause();
        while (causa != null && !(causa instanceof JacksonException)) {
            causa = causa.getCause();
        }
        if (causa == null) {
            return null;
        }
        StringBuilder caminho = new StringBuilder();
        for (JacksonException.Reference referencia : ((JacksonException) causa).getPath()) {
            if (referencia.getPropertyName() != null) {
                if (!caminho.isEmpty()) {
                    caminho.append('.');
                }
                caminho.append(referencia.getPropertyName());
            } else if (referencia.getIndex() >= 0) {
                caminho.append('[').append(referencia.getIndex()).append(']');
            }
        }
        return caminho.isEmpty() ? null : caminho.toString();
    }

    private static List<ErroCampo> erros(Exception ex) {
        if (ex instanceof MethodArgumentNotValidException invalido) {
            return erros(invalido.getBindingResult());
        }
        if (ex instanceof HandlerMethodValidationException invalido) {
            List<ErroCampo> erros = new ArrayList<>();
            invalido.getParameterValidationResults().forEach(resultado -> {
                if (resultado instanceof ParameterErrors errosDoObjeto) {
                    errosDoObjeto.getFieldErrors().forEach(erro -> erros.add(erroDeCampo(erro)));
                    errosDoObjeto.getGlobalErrors().forEach(erro -> erros.add(
                            new ErroCampo(resultado.getMethodParameter().getParameterName(), mensagem(erro))));
                } else {
                    String parametro = resultado.getMethodParameter().getParameterName();
                    resultado.getResolvableErrors().forEach(erro -> erros.add(new ErroCampo(parametro, mensagem(erro))));
                }
            });
            return erros;
        }
        return List.of();
    }

    private static List<ErroCampo> erros(BindingResult resultado) {
        List<ErroCampo> erros = new ArrayList<>();
        resultado.getFieldErrors().forEach(erro -> erros.add(erroDeCampo(erro)));
        resultado.getGlobalErrors().forEach(erro -> erros.add(new ErroCampo(erro.getObjectName(), mensagem(erro))));
        return erros;
    }

    /** Falha de conversao (ex.: status inexistente num filtro) nao repassa o texto do framework. */
    private static ErroCampo erroDeCampo(FieldError erro) {
        return new ErroCampo(erro.getField(), erro.isBindingFailure() ? "valor invalido" : mensagem(erro));
    }

    private static String mensagem(MessageSourceResolvable erro) {
        return erro.getDefaultMessage() != null ? erro.getDefaultMessage() : "valor invalido";
    }
}
