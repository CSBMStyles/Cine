package com.unicine.test.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import com.unicine.exception.BusinessRuleException;
import com.unicine.service.showing.HorarioServicio;
import com.unicine.repository.theater.SalaRepo;
import com.unicine.transfer.dto.request.HorarioRequest;
import com.unicine.transfer.dto.response.HorarioResponse;
import com.unicine.util.validation.catalog.domain.ShowingErrorCatalog;

// Important: El @Transactional se utiliza para que las pruebas no afecten la base de datos, es decir, que no se guarden los cambios realizados en las pruebas

@SpringBootTest
@Transactional
public class HorarioServicioTest {

    @Autowired
    private HorarioServicio horarioServicio;

    @Autowired
    private SalaRepo salaRepo;

    private LocalDateTime fechaFutura(int hora, int minuto) {
        return LocalDateTime.now(ZoneId.of("America/Bogota")).plusDays(30)
                .withHour(hora).withMinute(minuto).withSecond(0).withNano(0);
    }

    // 🟩

    @Test
    @Sql("classpath:dataset.sql")
    public void registrar() {

        LocalDateTime fechaInicio = fechaFutura(20, 0);
        LocalDateTime fechaFin = fechaFutura(22, 0);

        HorarioRequest horarioRequest = HorarioRequest.builder()
                .fechaInicio(fechaInicio)
                .fechaFin(fechaFin)
                .build();

        Integer salaCodigo;

        try {
            salaCodigo = salaRepo.findById(2).orElse(null).getCodigo();

            System.out.println("Sala encontrada con codigo: " + salaCodigo);

        } catch (Exception e) {
            System.out.println("Mensaje de error: " + e.getMessage());



            throw new RuntimeException(e);

        }

        try {
            HorarioResponse actualizado = horarioServicio.registrar(horarioRequest, salaCodigo);

            Assertions.assertNotNull(actualizado);
            Assertions.assertEquals(fechaInicio, actualizado.getFechaInicio());

        } catch (Exception e) {
            System.out.println("Mensaje de error: " + e.getMessage());



            throw new RuntimeException(e);

        }
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void actualizar() {

        LocalDateTime fechaInicio = fechaFutura(15, 0);
        LocalDateTime fechaFin = fechaFutura(16, 0);

        HorarioResponse horario;

        try {
            horario = horarioServicio.obtener(7).orElse(null);

        } catch (Exception e) {
            System.out.println("Mensaje de error: " + e.getMessage());



            throw new RuntimeException(e);

        }
        
        try {
            HorarioRequest horarioRequest = HorarioRequest.builder()
                    .codigo(horario.getCodigo())
                    .fechaInicio(fechaInicio)
                    .fechaFin(fechaFin)
                    .build();

            HorarioResponse actualizado = horarioServicio.actualizar(horarioRequest);

            Assertions.assertNotNull(actualizado);
            Assertions.assertEquals(fechaInicio, actualizado.getFechaInicio());

        } catch (Exception e) {
            System.out.println("Mensaje de error: " + e.getMessage());



            throw new RuntimeException(e);

        }
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void eliminar() {

        try {
            horarioServicio.eliminar(1, true);

        } catch (Exception e) {
            System.out.println("Mensaje de error: " + e.getMessage());



            throw new RuntimeException(e);

        }

        try {
            horarioServicio.obtener(1);

        } catch (Exception e) { 

            Assertions.assertThrows(Exception.class, () -> {throw e;}); 

            System.out.println(e.getMessage());
        }
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void obtener() {

        Integer codigo = 1;

        try {
            HorarioResponse horario = horarioServicio.obtener(codigo).orElse(null);

            Assertions.assertEquals(codigo, horario.getCodigo());

            System.out.println("\n" + "Registro encontrado:" + "\n" + horario);

        } catch (Exception e) {
            System.out.println("Mensaje de error: " + e.getMessage());



            throw new RuntimeException(e);

        }
    }

    @Test
    @Sql("classpath:dataset.sql")
    public void listar() {

        try {
            List<HorarioResponse> lista = horarioServicio.listar();

            Assertions.assertEquals(8, lista.size());

            System.out.println("\n" + "Listado de registros:");

            lista.forEach(System.out::println);

        } catch (Exception e) {
            System.out.println("Mensaje de error: " + e.getMessage());



            throw new RuntimeException(e);

        }
    }

    // 🟥

    @ParameterizedTest
    @CsvSource({
        // Caso 1: Intervalo completamente dentro del horario existente {03:00 - 04:00}
        "30, 59",
        // Caso 2: La hora de inicio es anterior, pero el final se cruza {final en 03:30}
        "-30, 30",
        // Caso 3: La hora de inicio se cruza, pero el final es posterior {inicia a 03:30 y final posterior a 04:00}
        "30, 90"
    })
    @Sql("classpath:dataset.sql")
    public void registrarSolapado(int inicioMinutos, int finMinutos) throws Exception {

        LocalDateTime fechaBase = fechaFutura(3, 0);

        // Mueve el horario 5 (funcion 5, sala 2) a una fecha futura para probar el solape
        HorarioResponse horarioExistente = horarioServicio.obtener(5).orElse(null);
        horarioServicio.actualizar(HorarioRequest.builder()
                .codigo(horarioExistente.getCodigo())
                .fechaInicio(fechaBase)
                .fechaFin(fechaBase.plusHours(1))
                .build());

        LocalDateTime fechaInicio = fechaBase.plusMinutes(inicioMinutos);
        LocalDateTime fechaFin = fechaBase.plusMinutes(finMinutos);

        // Se crea el objeto Horario con los tiempos parametrizados
        HorarioRequest horarioRequest = HorarioRequest.builder()
                .fechaInicio(fechaInicio)
                .fechaFin(fechaFin)
                .build();
    
        Integer salaCodigo;
        try {
            // Se obtiene la sala usando el validator en este caso se usa el id 2 para ejemplificar
            salaCodigo = salaRepo.findById(2).orElse(null).getCodigo();

            System.out.println("Sala encontrada con codigo: " + salaCodigo);

        } catch (Exception e) {
            System.out.println("Mensaje de error: " + e.getMessage());



            throw new RuntimeException(e);

        }
    
        BusinessRuleException exception = Assertions.assertThrows(
                BusinessRuleException.class,
                () -> horarioServicio.registrar(horarioRequest, salaCodigo));

        Assertions.assertEquals(
                ShowingErrorCatalog.DOMAIN_SHOWING_BUSINESS_RULE_SCHEDULE_OVERLAP.getCode(),
                exception.getErrorCode());
    }
}
