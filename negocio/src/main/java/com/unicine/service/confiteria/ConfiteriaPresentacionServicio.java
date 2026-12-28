package com.unicine.service.confiteria;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.unicine.transfer.dto.request.ConfiteriaPresentacionRequest;
import com.unicine.transfer.dto.request.PresentacionFiltro;
import com.unicine.transfer.dto.response.ConfiteriaPresentacionResponse;
import com.unicine.util.pagination.PageResponse;

import org.springframework.data.domain.Pageable;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Servicio para la gestion de presentaciones de confiteria.
 * 
 * Una presentacion define una porcion/unidad de medida y su precio.
 * El precio y el precioBase son editables por administrador y administrador de teatro.
 */
public interface ConfiteriaPresentacionServicio {

    // 3️⃣ Funciones del Administrador Teatro

    ConfiteriaPresentacionResponse registrar(@Valid ConfiteriaPresentacionRequest request) throws Exception;

    ConfiteriaPresentacionResponse actualizar(@Valid ConfiteriaPresentacionRequest request, LocalDateTime fechaExpiracionTemporal) throws Exception;

    // 1️⃣ Funciones del Administrador

    void eliminar(
            @NotNull(message = "El codigo no puede estar vacio")
            @Positive(message = "El codigo debe ser un numero positivo")
            Integer codigo,
            boolean confirmacion) throws Exception;

    // *️⃣ Funciones Generales

    Optional<ConfiteriaPresentacionResponse> obtener(
            @NotNull(message = "El codigo no puede estar vacio")
            @Positive(message = "El codigo debe ser un numero positivo")
            Integer codigo) throws Exception;

    List<ConfiteriaPresentacionResponse> listar();

    PageResponse<ConfiteriaPresentacionResponse> listarPaginado(PresentacionFiltro filtro, Pageable pageable);

    List<ConfiteriaPresentacionResponse> listarPorConfiteria(Integer codigoConfiteria) throws Exception;

    List<ConfiteriaPresentacionResponse> listarConDescuentoTemporal();
}
