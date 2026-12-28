package com.unicine.api.controller;

import java.util.List;
import java.util.Set;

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
import com.unicine.service.showing.FuncionEsquemaServicio;
import com.unicine.service.showing.FuncionServicio;
import com.unicine.transfer.dto.request.FuncionEsquemaFiltro;
import com.unicine.transfer.dto.request.FuncionEsquemaRequest;
import com.unicine.transfer.dto.response.FuncionEsquemaResponse;
import com.unicine.util.pagination.PageResponse;
import com.unicine.util.pagination.PageableFactory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/**
 * Controller de esquemas de funcion — ocupacion de sillas por funcion.
 * Lectura publica (la usa la cartelera); escritura solo ADMIN o ADMINISTRADOR_TEATRO.
 */
@RestController
@RequestMapping("/api/funcion-esquemas")
@Validated
@Tag(name = "Esquemas de función", description = "Ocupación de sillas por función")
public class FuncionEsquemaController {

    private static final Set<String> CAMPOS_ORDENABLES = Set.of("codigo");

    private final FuncionEsquemaServicio esquemaServicio;
    private final FuncionServicio funcionServicio;

    public FuncionEsquemaController(FuncionEsquemaServicio esquemaServicio, FuncionServicio funcionServicio) {
        this.esquemaServicio = esquemaServicio;
        this.funcionServicio = funcionServicio;
    }

    // SECTION: 3️⃣ Funciones del Administrador Teatro

    @PostMapping
    @Operation(summary = "Registrar esquema", description = "Solo ADMIN o ADMINISTRADOR_TEATRO.")
    public ResponseEntity<FuncionEsquemaResponse> registrar(
            @Valid @RequestBody FuncionEsquemaRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!principal.esGestorCatalogo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Integer teatro = teatroDeFuncion(request.getFuncionCodigo());
        if (teatro != null && fueraDeAlcance(principal, teatro)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(esquemaServicio.registrar(request));
    }

    @PutMapping("/{codigo}")
    @Operation(summary = "Actualizar esquema", description = "Solo ADMIN o ADMINISTRADOR_TEATRO.")
    public ResponseEntity<FuncionEsquemaResponse> actualizar(
            @PathVariable @Positive Integer codigo,
            @Valid @RequestBody FuncionEsquemaRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!principal.esGestorCatalogo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        request.setCodigo(codigo);
        var existente = esquemaServicio.obtener(codigo);
        Integer teatroExistente = existente.isPresent()
                ? teatroDeFuncion(existente.get().getFuncionCodigo())
                : null;
        Integer teatroSolicitado = teatroDeFuncion(request.getFuncionCodigo());
        if ((teatroExistente != null && fueraDeAlcance(principal, teatroExistente))
                || (teatroSolicitado != null && fueraDeAlcance(principal, teatroSolicitado))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(esquemaServicio.actualizar(request));
    }

    // !SECTION
    // SECTION: 1️⃣ Funciones del Administrador

    @DeleteMapping("/{codigo}")
    @Operation(summary = "Eliminar esquema — requiere ?confirmacion=true", description = "Solo ADMIN.")
    public ResponseEntity<Void> eliminar(
            @PathVariable @Positive Integer codigo,
            @RequestParam boolean confirmacion,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!principal.esAdministrador()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        esquemaServicio.eliminar(codigo, confirmacion);
        return ResponseEntity.noContent().build();
    }

    // !SECTION
    // SECTION: *️⃣ Funciones Generales

    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener esquema por código")
    public ResponseEntity<FuncionEsquemaResponse> obtener(
            @PathVariable @Positive Integer codigo) throws Exception {
        return esquemaServicio.obtener(codigo)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @Operation(summary = "Listar esquemas",
            description = "Lectura pública. Filtros: ?funcion= | "
                    + "paginación: ?page=0&size=10&sort=codigo&direction=asc|desc")
    public ResponseEntity<PageResponse<FuncionEsquemaResponse>> listar(
            @RequestParam(required = false) Integer funcion,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction) {

        var pageable = PageableFactory.of(page, size, sort, direction, CAMPOS_ORDENABLES, "codigo");
        return ResponseEntity.ok(esquemaServicio.listarPaginado(
                new FuncionEsquemaFiltro(funcion), pageable));
    }

    // !SECTION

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

    private Integer teatroDeFuncion(Integer funcionCodigo) throws Exception {
        if (funcionCodigo == null) {
            return null;
        }
        return funcionServicio.obtener(funcionCodigo)
                .map(f -> f.getSala() == null || f.getSala().getTeatro() == null
                        ? null
                        : f.getSala().getTeatro().getCodigo())
                .orElse(null);
    }
}
