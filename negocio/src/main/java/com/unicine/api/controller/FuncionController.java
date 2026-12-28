package com.unicine.api.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.unicine.security.UsuarioPrincipal;
import com.unicine.service.purchase.EntradaServicio;
import com.unicine.service.showing.FuncionServicio;
import com.unicine.service.theater.SalaServicio;
import com.unicine.transfer.dto.request.FuncionFiltro;
import com.unicine.transfer.dto.request.FuncionRequest;
import com.unicine.transfer.dto.response.DetalleSillaResponse;
import com.unicine.transfer.dto.response.FuncionResponse;
import com.unicine.util.pagination.PageResponse;
import com.unicine.util.pagination.PageableFactory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/**
 * Controller de cartelera — lectura publica + sillas ocupadas.
 */
@RestController
@RequestMapping("/api/funciones")
@Validated
@Tag(name = "Funciones", description = "Cartelera y funciones")
public class FuncionController {

    private static final Map<String, String> CAMPOS_ORDENABLES = Map.of(
            "codigo", "codigo",
            "precio", "precio",
            "fecha", "horario.fechaInicio");

    private final FuncionServicio funcionServicio;
    private final EntradaServicio entradaServicio;
    private final SalaServicio salaServicio;

    public FuncionController(FuncionServicio funcionServicio, EntradaServicio entradaServicio,
            SalaServicio salaServicio) {
        this.funcionServicio = funcionServicio;
        this.entradaServicio = entradaServicio;
        this.salaServicio = salaServicio;
    }

    // SECTION: 3️⃣ Funciones del Administrador Teatro

    @PostMapping
    @Operation(summary = "Registrar función", description = "Solo ADMIN o ADMINISTRADOR_TEATRO de su teatro.")
    public ResponseEntity<FuncionResponse> registrar(
            @Valid @RequestBody FuncionRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!principal.esGestorCatalogo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Integer teatro = teatroDeSala(request.getSalaCodigo());
        if (teatro != null && fueraDeAlcance(principal, teatro)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(funcionServicio.registrar(request));
    }

    @PutMapping("/{codigo}")
    @Operation(summary = "Actualizar función", description = "Solo ADMIN o ADMINISTRADOR_TEATRO de su teatro.")
    public ResponseEntity<FuncionResponse> actualizar(
            @PathVariable @Positive Integer codigo,
            @Valid @RequestBody FuncionRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!principal.esGestorCatalogo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        request.setCodigo(codigo);
        Integer teatroExistente = funcionServicio.obtener(codigo)
                .map(f -> f.getSala() == null || f.getSala().getTeatro() == null
                        ? null
                        : f.getSala().getTeatro().getCodigo())
                .orElse(null);
        Integer teatroSolicitado = teatroDeSala(request.getSalaCodigo());
        if ((teatroExistente != null && fueraDeAlcance(principal, teatroExistente))
                || (teatroSolicitado != null && fueraDeAlcance(principal, teatroSolicitado))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(funcionServicio.actualizar(request));
    }

    @DeleteMapping("/{codigo}")
    @Operation(summary = "Eliminar función",
            description = "Solo ADMIN o ADMINISTRADOR_TEATRO de su teatro. Requiere ?confirmacion=true.")
    public ResponseEntity<Void> eliminar(
            @PathVariable @Positive Integer codigo,
            @RequestParam boolean confirmacion,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!principal.esGestorCatalogo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        var funcion = funcionServicio.obtener(codigo);
        if (funcion.isPresent()) {
            Integer teatro = funcion.get().getSala() == null || funcion.get().getSala().getTeatro() == null
                    ? null
                    : funcion.get().getSala().getTeatro().getCodigo();
            if (teatro != null && fueraDeAlcance(principal, teatro)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }
        funcionServicio.eliminar(codigo, confirmacion);
        return ResponseEntity.noContent().build();
    }

    // !SECTION
    // SECTION: *️⃣ Funciones Generales

    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener función por código")
    public ResponseEntity<FuncionResponse> obtener(@PathVariable @Positive Integer codigo) throws Exception {
        return funcionServicio.obtener(codigo)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @Operation(summary = "Listar funciones",
            description = "Cartelera pública. Filtros: ?pelicula=&sala=&ciudad=&fecha=YYYY-MM-DD. "
                    + "Paginación: ?page=0&size=10&sort=codigo|precio|fecha&direction=asc|desc.")
    public ResponseEntity<PageResponse<FuncionResponse>> listar(
            @RequestParam(required = false) Integer pelicula,
            @RequestParam(required = false) Integer sala,
            @RequestParam(required = false) Integer ciudad,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction) {

        var pageable = PageableFactory.of(page, size, sort, direction,
                CAMPOS_ORDENABLES, "codigo", Sort.Direction.ASC);
        var filtro = new FuncionFiltro(pelicula, sala, ciudad, fecha);
        return ResponseEntity.ok(funcionServicio.listarPaginado(filtro, pageable));
    }

    // !SECTION
    // SECTION: *️⃣ Funciones Generales

    @GetMapping("/{codigo}/sillas-ocupadas")
    @Operation(summary = "Sillas ocupadas de la función")
    public ResponseEntity<List<DetalleSillaResponse>> sillasOcupadas(
            @PathVariable @Positive Integer codigo) throws Exception {
        funcionServicio.obtener(codigo).orElseThrow(() -> new com.unicine.exception.ResourceNotFoundException(
                com.unicine.util.validation.catalog.domain.ShowingErrorCatalog.DOMAIN_SHOWING_ENTITY_FUNCTION_NOT_FOUND));
        List<DetalleSillaResponse> ocupadas = entradaServicio.obtenerSillasOcupadas(codigo);
        return ResponseEntity.ok(ocupadas);
    }

    /**
     * Alcance por teatro (5.2 B4): el ADMIN opera en todos; el resto solo en
     * los teatros de su claim teatroIds. Teatro desconocido niega por defecto.
     */
    private boolean fueraDeAlcance(UsuarioPrincipal principal, Integer teatroCodigo) {
        if (principal.esAdministrador()) {
            return false;
        }
        List<Integer> teatros = principal.getTeatroIds();
        return teatroCodigo == null || teatros == null || !teatros.contains(teatroCodigo);
    }

    private Integer teatroDeSala(Integer salaCodigo) throws Exception {
        if (salaCodigo == null) {
            return null;
        }
        return salaServicio.obtener(salaCodigo)
                .map(s -> s.getTeatro() == null ? null : s.getTeatro().getCodigo())
                .orElse(null);
    }

    // !SECTION
}
