package com.unicine.api.controller;

import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.unicine.security.UsuarioPrincipal;
import com.unicine.service.purchase.CompraServicio;
import com.unicine.service.user.ClienteServicio;
import com.unicine.transfer.dto.request.ClienteRequest;
import com.unicine.transfer.dto.request.CompraFiltro;
import com.unicine.transfer.dto.response.ClienteResponse;
import com.unicine.transfer.dto.response.CompraResponse;
import com.unicine.util.pagination.PageResponse;
import com.unicine.util.pagination.PageableFactory;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/**
 * Controller para perfil propio y administracion de clientes.
 * Ownership: /me usa el principal; /{cedula} solo si cedula == principal o rol ADMIN.
 */
@RestController
@RequestMapping("/api/clientes")
@Validated
@Tag(name = "Clientes", description = "Perfil y administración de clientes")
public class ClienteController {

    private static final Set<String> CAMPOS_ORDENABLES_CLIENTE =
            Set.of("cedula", "nombre", "apellido", "correo", "estado");
    private static final Set<String> CAMPOS_ORDENABLES_COMPRA =
            Set.of("codigo", "fechaCompra", "valorTotal", "estado");

    private final ClienteServicio clienteServicio;
    private final CompraServicio compraServicio;

    public ClienteController(ClienteServicio clienteServicio, CompraServicio compraServicio) {
        this.clienteServicio = clienteServicio;
        this.compraServicio = compraServicio;
    }

    // SECTION: 2️⃣ Funciones del Cliente

    @GetMapping("/me")
    @Operation(summary = "Obtener mi perfil", description = "Requiere autenticación. Devuelve el cliente del principal sin password.")
    public ResponseEntity<ClienteResponse> obtenerMiPerfil(@AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        return clienteServicio.obtener(principal.getCedula())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/me")
    @Operation(summary = "Actualizar mi perfil", description = "Ignora cedula del body, usa la del principal. Valida duplicados y edad.")
    public ResponseEntity<ClienteResponse> actualizarMiPerfil(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @Valid @RequestBody ClienteRequest request) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        request.setCedula(principal.getCedula());
        request.setEstado(true);
        ClienteResponse response = clienteServicio.actualizar(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{cedula}")
    @Operation(summary = "Obtener cliente por cédula", description = "Solo propio o ADMIN. Por ahora valida ownership manual.")
    public ResponseEntity<ClienteResponse> obtenerPorCedula(
            @PathVariable @Positive Integer cedula,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        // Si no es ADMIN y pide otro cedula -> 403
        if (!principal.esAdministrador() && !principal.getCedula().equals(cedula)) {
            return ResponseEntity.status(403).build();
        }
        return clienteServicio.obtener(cedula)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{cedula}")
    @Operation(summary = "Eliminar cliente — requiere ?confirmacion=true", description = "Solo propio o ADMIN.")
    public ResponseEntity<Void> eliminar(
            @PathVariable @Positive Integer cedula,
            @RequestParam boolean confirmacion,
            @AuthenticationPrincipal UsuarioPrincipal principal) throws Exception {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        if (!principal.esAdministrador() && !principal.getCedula().equals(cedula)) {
            return ResponseEntity.status(403).build();
        }
        clienteServicio.eliminar(cedula, confirmacion);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/compras")
    @Operation(summary = "Historial de mis compras",
            description = "Alias de GET /api/compras?cliente=me. "
                    + "?page=0&size=10&sort=codigo|fechaCompra|valorTotal|estado&direction=asc|desc. "
                    + "Orden fechaCompra DESC. Vacío → página vacía.")
    public ResponseEntity<PageResponse<CompraResponse>> misCompras(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        var pageable = PageableFactory.of(page, size, sort, direction,
                CAMPOS_ORDENABLES_COMPRA, "fechaCompra", Sort.Direction.DESC);
        return ResponseEntity.ok(compraServicio.listarPaginado(
                new CompraFiltro(principal.getCedula()), pageable));
    }

    // !SECTION
    // SECTION: 1️⃣ Funciones del Administrador

    @GetMapping
    @Operation(summary = "Listar clientes",
            description = "Solo rol ADMINISTRADOR. 401 sin auth, 403 sin rol. "
                    + "Paginación: ?page=0&size=10&sort=cedula|nombre|apellido|correo|estado&direction=asc|desc.")
    public ResponseEntity<PageResponse<ClienteResponse>> listar(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        if (!principal.esAdministrador()) {
            return ResponseEntity.status(403).build();
        }
        var pageable = PageableFactory.of(page, size, sort, direction,
                CAMPOS_ORDENABLES_CLIENTE, "cedula");
        return ResponseEntity.ok(clienteServicio.listarPaginado(pageable));
    }

    // !SECTION
}
