package com.ufcg.psoft.commerce.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ufcg.psoft.commerce.base.TipoDeAtivo;
import com.ufcg.psoft.commerce.dtos.compra.CompraResponseDTO;
import com.ufcg.psoft.commerce.dtos.resgate.ResgateResponseDTO;
import com.ufcg.psoft.commerce.dtos.transacao.TransacaoResponseDTO;
import com.ufcg.psoft.commerce.enums.*;
import com.ufcg.psoft.commerce.models.ativo.Ativo;
import com.ufcg.psoft.commerce.models.ativo.tipo.Acao;
import com.ufcg.psoft.commerce.models.ativo.tipo.CriptoMoeda;
import com.ufcg.psoft.commerce.models.ativo.tipo.TesouroDireto;
import com.ufcg.psoft.commerce.models.carteira.Carteira;
import com.ufcg.psoft.commerce.models.transacao.Compra;
import com.ufcg.psoft.commerce.models.transacao.Resgate;
import com.ufcg.psoft.commerce.models.usuario.Administrador;
import com.ufcg.psoft.commerce.models.usuario.Cliente;
import com.ufcg.psoft.commerce.repositories.*;
import org.junit.jupiter.api.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.http.MediaType;
import com.fasterxml.jackson.core.type.TypeReference;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Testes do controlador de Transacao")
public class TransacaoControllerTests {

    final String URI_TRANSACOES = "/transacoes";
    final String CODIGO_ACESSO_VALIDO = "123456";
    final String CODIGO_ACESSO_INVALIDO = "000000";

    @Autowired
    MockMvc driver;

    @Autowired
    ResgateRepository resgateRepository;

    @Autowired
    CompraRepository compraRepository;

    @Autowired
    ClienteRepository clienteRepository;

    @Autowired
    AtivoRepository ativoRepository;

    @Autowired
    TipoDeAtivoRepository tipoDeAtivoRepository;

    @Autowired
    AdministradorRepository administradorRepository;

    @Autowired
    ModelMapper modelMapper;

    ObjectMapper objectMapper = new ObjectMapper();

    List<Ativo> ativos;
    List<Cliente> clientes;

    List<Compra> compras;
    List<Resgate> resgates;

    @BeforeEach
    void setup() {
        // limpa o banco
        resgateRepository.deleteAll();
        compraRepository.deleteAll();
        ativoRepository.deleteAll();
        tipoDeAtivoRepository.deleteAll();
        clienteRepository.deleteAll();
        administradorRepository.deleteAll();

        clientes = new ArrayList<>();
        ativos = new ArrayList<>();
        compras = new ArrayList<>();
        resgates = new ArrayList<>();

        objectMapper.registerModule(new JavaTimeModule());

        administradorRepository.save(
                Administrador.builder()
                        .nome("Admin")
                        .codigoAcesso(CODIGO_ACESSO_VALIDO)
                        .build()
        );

        // cria tipos de ativo
        TesouroDireto tesouro = tipoDeAtivoRepository.save(new TesouroDireto());
        CriptoMoeda cripto = tipoDeAtivoRepository.save(new CriptoMoeda());
        Acao acao = tipoDeAtivoRepository.save(new Acao());

        // cria clientes e ativos
        for (int i = 1; i <= 3; i++) {
            criarAtivo("Ativo" + i, tesouro, 100.0 * i, StatusDisponibilidade.DISPONIVEL);
            criarCliente("Cliente" + i, (i % 2 == 0 ? TipoPlano.NORMAL : TipoPlano.PREMIUM));
        }
        for (int i = 4; i <= 5; i++) {
            criarAtivo("Ativo" + i, cripto, 200.0 * i, StatusDisponibilidade.DISPONIVEL);
        }
        for (int i = 6; i <= 7; i++) {
            criarAtivo("Ativo" + i, acao, 300.0 * i, StatusDisponibilidade.INDISPONIVEL);
        }

        // cria e salva exemplos de compras e resgates
        for (int i = 0; i < 3; i++) {
            Compra compra = Compra.builder()
                    .idCliente(clientes.get(i).getId())
                    .idAtivo(ativos.get(i * 2).getId()) // só para pegar alguns ativos distintos
                    .quantidade(i + 1.0)
                    .precoUnitario(100.0 * (i + 1))
                    .valorTotal((i + 1.0) * 100.0 * (i + 1))
                    .dataSolicitacao(LocalDateTime.of(2025, 9, 8, 10 + i, 0))
                    .build();

            compras.add(compraRepository.save(compra));

            Resgate resgate = Resgate.builder()
                    .idCliente(clientes.get(i).getId())
                    .idAtivo(ativos.get(i * 2).getId())
                    .quantidade((i + 1) * 2.0)
                    .precoUnitario(100.0 * (i + 1))
                    .valorTotal((i + 1) * 200.0)
                    .dataSolicitacao(LocalDateTime.of(2025, 9, 8, 13 + i, 0))
                    .imposto(10.0)
                    .build();

            resgates.add(resgateRepository.save(resgate));
        }
    }

    private void criarCliente(String nome, TipoPlano tipo) {
        Carteira carteira = Carteira.builder()
                .balanco(200.0)
                .build();

        Cliente cliente = clienteRepository.save(
                Cliente.builder()
                        .nome(nome)
                        .endereco("Avenida Paris, 5987, Campina Grande - PB")
                        .codigoAcesso(CODIGO_ACESSO_VALIDO)
                        .plano(tipo)
                        .carteira(carteira)
                        .build()
        );

        clientes.add(cliente);
    }

    private void criarAtivo(String nome, TipoDeAtivo tipo, double valor, StatusDisponibilidade status) {
        Ativo ativo = ativoRepository.save(
                Ativo.builder()
                        .nome(nome)
                        .descricao(nome) // obrigatório para não quebrar integridade
                        .tipo(tipo)
                        .valor(valor)
                        .statusDisponibilidade(status)
                        .interessadosCotacao(new ArrayList<>())
                        .interessadosDisponibilidade(new ArrayList<>())
                        .build()
        );
        ativos.add(ativo);
    }

    private List<TransacaoResponseDTO> mapTransacoesEsperadas(List<Compra> compras, List<Resgate> resgates) {
        List<TransacaoResponseDTO> list = new ArrayList<>();

        // mapeia compras
        for (Compra c : compras) {
            list.add(TransacaoResponseDTO.builder()
                    .compra(modelMapper.map(c, CompraResponseDTO.class))
                    .build());
        }

        // mapeia resgates
        for (Resgate r : resgates) {
            list.add(TransacaoResponseDTO.builder()
                    .resgate(modelMapper.map(r, ResgateResponseDTO.class))
                    .build());
        }

        // ordena DESC por data de solicitação
        list.sort(Comparator.comparing(
                t -> t.getCompra() != null ? t.getCompra().getDataSolicitacao() : t.getResgate().getDataSolicitacao(),
                Comparator.reverseOrder()
        ));

        return list;
    }

    @AfterEach
    void tearDown() {
        resgateRepository.deleteAll();
        compraRepository.deleteAll();
        ativoRepository.deleteAll();
        tipoDeAtivoRepository.deleteAll();
        clienteRepository.deleteAll();
        administradorRepository.deleteAll();
    }

    @Nested
    @DisplayName("GET /transacoes - Administrador pode consultar todas transações, filtrando ou não")
    class listarTransacoes {

        @Test
        @DisplayName("Deve retornar exceção quando o código do admin for inválido")
        void quandoCodigoAcessoInvalido() throws Exception {
            driver.perform(get(URI_TRANSACOES)
                            .param("codigoAcesso", CODIGO_ACESSO_INVALIDO)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andDo(print())
                    .andExpect(jsonPath("$.message", containsString("Codigo de acesso invalido!")));

        }

        @Test
        @DisplayName("Deve retornar uma lista vazia quando não tiver sido negociado nada ainda")
        void listarZeroTransacoes() throws Exception {
            // Garante que não existam transações salvas
            compraRepository.deleteAll();
            resgateRepository.deleteAll();
            compras.clear();
            resgates.clear();

            String jsonResponse = driver.perform(get(URI_TRANSACOES)
                            .param("codigoAcesso", CODIGO_ACESSO_VALIDO)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andDo(print())
                    .andReturn().getResponse().getContentAsString();

            List<TransacaoResponseDTO> result = objectMapper.readValue(jsonResponse, new TypeReference<List<TransacaoResponseDTO>>() {});

            List<Compra> comprasEsperadas = compras;
            List<Resgate> resgatesEsperados = resgates;

            List<TransacaoResponseDTO> expected = mapTransacoesEsperadas(comprasEsperadas, resgatesEsperados);

            assertEquals(expected, result);
        }

        @Test
        @DisplayName("Deve retornar uma lista com todas as transações de compra e resgate")
        void listarTodasTransacoes() throws Exception {
            String jsonResponse = driver.perform(get(URI_TRANSACOES)
                            .param("codigoAcesso", CODIGO_ACESSO_VALIDO)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andDo(print())
                    .andReturn().getResponse().getContentAsString();

            List<TransacaoResponseDTO> result = objectMapper.readValue(jsonResponse, new TypeReference<List<TransacaoResponseDTO>>() {});

            List<Compra> comprasEsperadas = compras;
            List<Resgate> resgatesEsperados = resgates;

            List<TransacaoResponseDTO> expected = mapTransacoesEsperadas(comprasEsperadas, resgatesEsperados);

            assertEquals(expected, result);
        }

        @Test
        @DisplayName("Deve retornar uma lista de transações filtradas pelo tipoAtivo == TesouroDireto")
        void quandoFiltrarPorTesouroDireto() throws Exception {

        }

        @Test
        @DisplayName("Deve retornar uma lista de transações filtradas pelo tipoAtivo == Acao")
        void quandoFiltrarPorAcao() throws Exception {

        }

        @Test
        @DisplayName("Deve retornar uma lista de transações filtradas pelo tipoAtivo == CriptoMoeda")
        void quandoFiltrarPorCriptomoeda() throws Exception {

        }

        @Test
        @DisplayName("Deve retornar uma lista de transações filtradas por TipoAtivo")
        void quandoFiltrarDataTime() throws Exception {

        }

        @Test
        @DisplayName("Deve retornar uma lista de transações feitas por um cliente")
        void quandoFiltrarCliente() throws Exception {

        }


        @Test
        @DisplayName("Deve retornar uma lista de transações filtradas pelo tipoOperação == compra")
        void quandoFiltrarPorCompra() throws Exception {
            String jsonResponse = driver.perform(get(URI_TRANSACOES)
                            .param("codigoAcesso", CODIGO_ACESSO_VALIDO)
                            .param("tipoOperacao", "compra")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andDo(print())
                    .andReturn().getResponse().getContentAsString();

            List<TransacaoResponseDTO> result = objectMapper.readValue(jsonResponse, new TypeReference<List<TransacaoResponseDTO>>() {});

            List<Compra> comprasEsperadas = compras;
            List<Resgate> resgatesEsperados = List.of();

            List<TransacaoResponseDTO> expected = mapTransacoesEsperadas(comprasEsperadas, resgatesEsperados);

            assertEquals(expected, result);
        }

        @Test
        @DisplayName("Deve retornar uma lista de transações filtradas pelo tipoOperação == resgate")
        void quandoFiltrarPorResgate() throws Exception {
            String jsonResponse = driver.perform(get(URI_TRANSACOES)
                            .param("codigoAcesso", CODIGO_ACESSO_VALIDO)
                            .param("tipoOperacao", "resgate")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andDo(print())
                    .andReturn().getResponse().getContentAsString();

            List<TransacaoResponseDTO> result = objectMapper.readValue(jsonResponse, new TypeReference<List<TransacaoResponseDTO>>() {});

            List<Compra> comprasEsperadas = List.of();
            List<Resgate> resgatesEsperados = resgates;

            List<TransacaoResponseDTO> expected = mapTransacoesEsperadas(comprasEsperadas, resgatesEsperados);

            assertEquals(expected, result);
        }

    }
}
