package com.unicine.test.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import com.unicine.entity.movie.Comentario;
import com.unicine.repository.movie.ComentarioRepo;
import com.unicine.repository.movie.PeliculaRepo;
import com.unicine.repository.user.ClienteRepo;
import com.unicine.service.confiteria.ConfiteriaPresentacionServicio;
import com.unicine.service.confiteria.ConfiteriaServicio;
import com.unicine.service.movie.ComentarioServicio;
import com.unicine.service.purchase.CompraServicio;
import com.unicine.service.purchase.CuponServicio;
import com.unicine.service.showing.FuncionEsquemaServicio;
import com.unicine.service.showing.FuncionServicio;
import com.unicine.service.showing.HorarioServicio;
import com.unicine.service.theater.DistribucionSillaServicio;
import com.unicine.service.user.ClienteServicio;
import com.unicine.transfer.dto.request.ComentarioFiltro;
import com.unicine.transfer.dto.request.CompraFiltro;
import com.unicine.transfer.dto.request.ConfiteriaFiltro;
import com.unicine.transfer.dto.request.CuponFiltro;
import com.unicine.transfer.dto.request.FuncionEsquemaFiltro;
import com.unicine.transfer.dto.request.FuncionFiltro;
import com.unicine.transfer.dto.request.PresentacionFiltro;
import com.unicine.util.pagination.PageResponse;

/**
 * Pruebas de integracion del contrato estandar de listados paginados.
 * Verifica filtros combinados, metadatos, pagina vacia y ultima pagina sobre
 * los datos de dataset.sql.
 */
@SpringBootTest
@Transactional
public class ListadoPaginadoServicioTest {

    @Autowired
    private ConfiteriaServicio confiteriaServicio;

    @Autowired
    private FuncionServicio funcionServicio;

    @Autowired
    private CompraServicio compraServicio;

    @Autowired
    private CuponServicio cuponServicio;

    @Autowired
    private ConfiteriaPresentacionServicio presentacionServicio;

    @Autowired
    private FuncionEsquemaServicio funcionEsquemaServicio;

    @Autowired
    private DistribucionSillaServicio distribucionSillaServicio;

    @Autowired
    private ClienteServicio clienteServicio;

    @Autowired
    private ComentarioServicio comentarioServicio;

    @Autowired
    private HorarioServicio horarioServicio;

    @Autowired
    private ComentarioRepo comentarioRepo;

    @Autowired
    private ClienteRepo clienteRepo;

    @Autowired
    private PeliculaRepo peliculaRepo;

    // SECTION: Confiteria

    @Test
    @Sql("classpath:dataset.sql")
    public void confiteriaCombinaFiltrosYDevuelveMetadatos() {
        ConfiteriaFiltro filtro = new ConfiteriaFiltro(
                com.unicine.enums.confiteria.CategoriaConfiteria.SNACK, "crispeta");

        PageResponse<com.unicine.transfer.dto.response.ConfiteriaResponse> primera =
                confiteriaServicio.listarPaginado(filtro, PageRequest.of(0, 1, Sort.by("codigo")));

        assertThat(primera.totalElements()).isEqualTo(2);
        assertThat(primera.totalPages()).isEqualTo(2);
        assertThat(primera.first()).isTrue();
        assertThat(primera.last()).isFalse();
        assertThat(primera.content()).extracting("codigo").containsExactly(4);

        PageResponse<com.unicine.transfer.dto.response.ConfiteriaResponse> ultima =
                confiteriaServicio.listarPaginado(filtro, PageRequest.of(1, 1, Sort.by("codigo")));

        assertThat(ultima.last()).isTrue();
        assertThat(ultima.content()).extracting("codigo").containsExactly(5);
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void confiteriaDevuelvePaginaVacia() {
        PageResponse<com.unicine.transfer.dto.response.ConfiteriaResponse> pagina =
                confiteriaServicio.listarPaginado(
                        new ConfiteriaFiltro(null, "no-existe"),
                        PageRequest.of(0, 10, Sort.by("codigo")));

        assertThat(pagina.content()).isEmpty();
        assertThat(pagina.totalElements()).isZero();
        assertThat(pagina.totalPages()).isZero();
    }

    // !SECTION
    // SECTION: Funcion

    @Test
    @Sql("classpath:dataset.sql")
    public void funcionCombinaFiltrosYOrdenaPorFechaAlias() {
        FuncionFiltro filtro = new FuncionFiltro(3, 1, null, LocalDate.of(2026, 12, 24));
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "horario.fechaInicio"));

        PageResponse<com.unicine.transfer.dto.response.FuncionResponse> pagina =
                funcionServicio.listarPaginado(filtro, pageable);

        assertThat(pagina.totalElements()).isEqualTo(2);
        assertThat(pagina.content()).extracting("codigo").containsExactly(8, 7);
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void funcionFiltraPorCiudadYDevuelveVacioCuandoNoCoincide() {
        PageResponse<com.unicine.transfer.dto.response.FuncionResponse> porCiudad =
                funcionServicio.listarPaginado(
                        new FuncionFiltro(null, null, 1, null),
                        PageRequest.of(0, 10, Sort.by("codigo")));

        assertThat(porCiudad.content()).extracting("codigo").containsExactly(3);

        PageResponse<com.unicine.transfer.dto.response.FuncionResponse> vacia =
                funcionServicio.listarPaginado(
                        new FuncionFiltro(999, null, null, null),
                        PageRequest.of(0, 10, Sort.by("codigo")));

        assertThat(vacia.content()).isEmpty();
        assertThat(vacia.totalElements()).isZero();
    }

    // !SECTION
    // SECTION: Compra

    @Test
    @Sql("classpath:dataset.sql")
    public void compraFiltraPorClienteYOrdenaFechaDesc() {
        PageResponse<com.unicine.transfer.dto.response.CompraResponse> pagina =
                compraServicio.listarPaginado(
                        new CompraFiltro(1008000022),
                        PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "fechaCompra")));

        assertThat(pagina.totalElements()).isEqualTo(2);
        assertThat(pagina.content()).extracting("codigo").containsExactly(1, 5);
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void compraSinClienteListaTodosYClienteInexistenteVacio() {
        PageResponse<com.unicine.transfer.dto.response.CompraResponse> todas =
                compraServicio.listarPaginado(
                        new CompraFiltro(null),
                        PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "fechaCompra")));

        assertThat(todas.totalElements()).isEqualTo(6);

        PageResponse<com.unicine.transfer.dto.response.CompraResponse> vacia =
                compraServicio.listarPaginado(
                        new CompraFiltro(999),
                        PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "fechaCompra")));

        assertThat(vacia.content()).isEmpty();
        assertThat(vacia.totalElements()).isZero();
    }

    // !SECTION
    // SECTION: Cupon

    @Test
    @Sql("classpath:dataset.sql")
    public void cuponCombinaCriterioYRangoDescuento() {
        PageResponse<com.unicine.transfer.dto.response.CuponResponse> porCriterio =
                cuponServicio.listarPaginado(
                        new CuponFiltro("registro", null, null),
                        PageRequest.of(0, 10, Sort.by("codigo")));

        assertThat(porCriterio.content()).extracting("codigo").containsExactly(1);

        PageResponse<com.unicine.transfer.dto.response.CuponResponse> porRango =
                cuponServicio.listarPaginado(
                        new CuponFiltro(null, 0.10, 0.15),
                        PageRequest.of(0, 10, Sort.by("codigo")));

        assertThat(porRango.totalElements()).isEqualTo(2);
        assertThat(porRango.content()).extracting("codigo").containsExactly(1, 2);

        PageResponse<com.unicine.transfer.dto.response.CuponResponse> soloMax =
                cuponServicio.listarPaginado(
                        new CuponFiltro(null, null, 0.12),
                        PageRequest.of(0, 10, Sort.by("codigo")));

        assertThat(soloMax.content()).extracting("codigo").containsExactly(2);
    }

    // !SECTION
    // SECTION: Presentacion, FuncionEsquema, DistribucionSilla

    @Test
    @Sql("classpath:dataset.sql")
    public void presentacionFiltraPorConfiteriaYPagina() {
        PresentacionFiltro filtro = new PresentacionFiltro(7);

        PageResponse<com.unicine.transfer.dto.response.ConfiteriaPresentacionResponse> primera =
                presentacionServicio.listarPaginado(filtro, PageRequest.of(0, 1, Sort.by("codigo")));

        assertThat(primera.totalElements()).isEqualTo(2);
        assertThat(primera.totalPages()).isEqualTo(2);
        assertThat(primera.content()).extracting("codigo").containsExactly(7);

        PageResponse<com.unicine.transfer.dto.response.ConfiteriaPresentacionResponse> ultima =
                presentacionServicio.listarPaginado(filtro, PageRequest.of(1, 1, Sort.by("codigo")));

        assertThat(ultima.last()).isTrue();
        assertThat(ultima.content()).extracting("codigo").containsExactly(8);
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void funcionEsquemaFiltraPorFuncion() {
        PageResponse<com.unicine.transfer.dto.response.FuncionEsquemaResponse> pagina =
                funcionEsquemaServicio.listarPaginado(
                        new FuncionEsquemaFiltro(3),
                        PageRequest.of(0, 10, Sort.by("codigo")));

        assertThat(pagina.totalElements()).isEqualTo(1);
        assertThat(pagina.content()).extracting("codigo").containsExactly(3);
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void distribucionSillaDevuelveUltimaPagina() {
        PageResponse<com.unicine.transfer.dto.response.DistribucionSillaResponse> pagina =
                distribucionSillaServicio.listarPaginado(
                        PageRequest.of(2, 2, Sort.by("codigo")));

        assertThat(pagina.totalElements()).isEqualTo(5);
        assertThat(pagina.totalPages()).isEqualTo(3);
        assertThat(pagina.last()).isTrue();
        assertThat(pagina.content()).extracting("codigo").containsExactly(5);
    }

    // !SECTION
    // SECTION: Cliente, Comentario, Horario

    @Test
    @Sql("classpath:dataset.sql")
    public void clienteDevuelveUltimaPagina() {
        PageResponse<com.unicine.transfer.dto.response.ClienteResponse> pagina =
                clienteServicio.listarPaginado(PageRequest.of(2, 2, Sort.by("cedula")));

        assertThat(pagina.totalElements()).isEqualTo(5);
        assertThat(pagina.totalPages()).isEqualTo(3);
        assertThat(pagina.last()).isTrue();
        assertThat(pagina.content()).extracting("cedula").containsExactly(1009000011);
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void comentarioCombinaFiltrosYOrdenaPorFechaDesc() {
        var cliente = clienteRepo.findById(1008000022).orElseThrow();
        var pelicula = peliculaRepo.findById(4).orElseThrow();

        comentarioRepo.save(Comentario.builder()
                .texto("Comentario antiguo")
                .cliente(cliente)
                .pelicula(pelicula)
                .fecha(LocalDateTime.of(2026, 1, 1, 10, 0))
                .build());
        Comentario reciente = comentarioRepo.save(Comentario.builder()
                .texto("Comentario reciente")
                .cliente(cliente)
                .pelicula(pelicula)
                .fecha(LocalDateTime.of(2026, 6, 1, 10, 0))
                .build());

        PageResponse<com.unicine.transfer.dto.response.ComentarioResponse> pagina =
                comentarioServicio.listarPaginado(
                        new ComentarioFiltro(4, 1008000022),
                        PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "fecha")));

        assertThat(pagina.totalElements()).isEqualTo(2);
        assertThat(pagina.content().get(0).getCodigo()).isEqualTo(reciente.getCodigo());

        PageResponse<com.unicine.transfer.dto.response.ComentarioResponse> vacia =
                comentarioServicio.listarPaginado(
                        new ComentarioFiltro(999, null),
                        PageRequest.of(0, 10, Sort.by("codigo")));

        assertThat(vacia.content()).isEmpty();
        assertThat(vacia.totalElements()).isZero();
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void horarioDevuelveUltimaPagina() {
        PageResponse<com.unicine.transfer.dto.response.HorarioResponse> pagina =
                horarioServicio.listarPaginado(PageRequest.of(2, 3, Sort.by("codigo")));

        assertThat(pagina.totalElements()).isEqualTo(8);
        assertThat(pagina.totalPages()).isEqualTo(3);
        assertThat(pagina.last()).isTrue();
        assertThat(pagina.content()).extracting("codigo").containsExactly(7, 8);
    }

    // !SECTION
}
