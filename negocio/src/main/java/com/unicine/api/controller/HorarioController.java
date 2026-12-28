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
import com.unicine.service.showing.HorarioServicio;
import com.unicine.service.theater.SalaServicio;
import com.unicine.transfer.dto.request.HorarioRequest;
import com.unicine.transfer.dto.response.HorarioResponse;
import com.unicine.util.pagination.PageResponse;
import com.unicine.util.pagination.PageableFactory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/**
 * Controller de horarios — lectura publica + administracion de programacion.
 * Solape devuelve 400 con codigo de dominio (contrato 4.0, ver 4.5.2).
 * Escritura solo ADMIN o ADMINISTRADOR_TEATRO.
 */
@RestController
@RequestMapping("/api/horarios")
@Validated
@Tag(name = "Horarios", description = "Programación de horarios por sala")
public class HorarioController {

    private static final Set<String> CAMPOS_ORDENABLES =
            Set.of("codigo", "fechaInicio", "fechaFin");

    private final HorarioServicio horarioServicio;
    private final SalaServicio salaServicio;

    public HorarioController(HorarioServicio horarioServicio, SalaServicio salaServicio) {
        this.horarioServicio = horarioServicio;
        this.salaServicio = salaServicio;
    }

    // SECTION: 3️⃣ Funciones del Administrador Teatro

    @PostMapping
    @Operation(summary = "Registrar horario",
            description = "Requiere ?salaCodigo=. Solo ADMIN o ADMINISTRADOR_TEATRO. Solape → 400.")
    public ResponseEntity<HorarioResponse> registrar(
            @Valid @RequestBody HorarioRequest request,
            @RequestParam @Positive Integer salaCodigo,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!principal.esGestorCatalogo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Integer teatro = teatroDeSala(salaCodigo);
        if (teatro != null && fueraDeAlcance(principal, teatro)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(horarioServicio.registrar(request, salaCodigo));
    }

    @PutMapping("/{codigo}")
    @Operation(summary = "Actualizar horario", description = "Solo ADMIN o ADMINISTRADOR_TEATRO. Solape → 400.")
    public ResponseEntity<HorarioResponse> actualizar(
            @PathVariable @Positive Integer codigo,
            @Valid @RequestBody HorarioRequest request,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (!principal.esGestorCatalogo()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        var existente = horarioServicio.obtener(codigo);
        if (existente.isPresent() && fueraDeAlcance(principal, existente.get().getTeatroCodigo())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        request.setCodigo(codigo);
        return ResponseEntity.ok(horarioServicio.actualizar(request));
    }

    // !SECTION
    // SECTION: 1️⃣ Funciones del Administrador

    @DeleteMapping("/{codigo}")
    @Operation(summary = "Eliminar horario — requiere ?confirmacion=true", description = "Solo ADMIN.")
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
        horarioServicio.eliminar(codigo, confirmacion);
        return ResponseEntity.noContent().build();
    }

    // !SECTION
    // SECTION: *️⃣ Funciones Generales

    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener horario por código")
    public ResponseEntity<HorarioResponse> obtener(@PathVariable @Positive Integer codigo) throws Exception {
        return horarioServicio.obtener(codigo)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @Operation(summary = "Listar horarios",
            description = "Lectura pública. "
                    + "?page=0&size=10&sort=codigo|fechaInicio|fechaFin&direction=asc|desc")
    public ResponseEntity<PageResponse<HorarioResponse>> listar(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction) {
        var pageable = PageableFactory.of(page, size, sort, direction, CAMPOS_ORDENABLES, "codigo");
        return ResponseEntity.ok(horarioServicio.listarPaginado(pageable));
    }

    // !SECTION

    /**
     * Alcance por teatro (5.2 B4): el ADMIN opera en todos; el resto solo en
     * los teatros de su claim teatroIds. Teatro desconocido niega por defecto.
     * actualizar usa la sala de la funcion asociada; eliminar es solo ADMIN.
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
}
