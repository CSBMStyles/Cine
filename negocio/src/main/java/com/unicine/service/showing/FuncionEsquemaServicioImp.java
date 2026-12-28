package com.unicine.service.showing;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.google.gson.Gson;
import com.unicine.entity.showing.Funcion;
import com.unicine.entity.showing.FuncionEsquema;
import com.unicine.repository.showing.FuncionEsquemaRepo;
import com.unicine.repository.showing.FuncionEsquemaSpecifications;
import com.unicine.repository.showing.FuncionRepo;
import com.unicine.repository.theater.DistribucionSillaRepo;
import com.unicine.transfer.dto.request.FuncionEsquemaFiltro;
import com.unicine.transfer.dto.request.FuncionEsquemaRequest;
import com.unicine.transfer.dto.response.FuncionEsquemaResponse;
import com.unicine.transfer.mapper.FuncionEsquemaMapper;
import com.unicine.util.pagination.PageResponse;

import com.unicine.util.validation.catalog.domain.ShowingErrorCatalog;
import com.unicine.exception.ResourceNotFoundException;

@Service
@Validated
public class FuncionEsquemaServicioImp implements FuncionEsquemaServicio {

    // Note: Teoricamente se uitlizaria el @Autowired para inyectar dependencias, donde se instancia por si solo la clase que se necesita, pero se recomienda utilizar el constructor para eso, ya que el @Service no es va a instanciar
    private final FuncionEsquemaRepo funcionEsquemaRepo;

    private final FuncionEsquemaMapper funcionEsquemaMapper;

    private final DistribucionSillaRepo distribucionRepo;

    private final FuncionRepo funcionRepo;

    private final Gson gson = new Gson();

    public FuncionEsquemaServicioImp(FuncionEsquemaRepo funcionEsquemaRepo, FuncionEsquemaMapper funcionEsquemaMapper, DistribucionSillaRepo distribucionRepo, FuncionRepo funcionRepo) {
        this.funcionEsquemaRepo = funcionEsquemaRepo;
        this.funcionEsquemaMapper = funcionEsquemaMapper;
        this.distribucionRepo = distribucionRepo;
        this.funcionRepo = funcionRepo;
    }

    // SECTION: Metodos de soporte

    /**
     * Metodo para comprobar la presencia de la disposicion que se esta buscando
     * @param numero
     * @throws
     */
    private void validarExiste(Optional<FuncionEsquema> funcionEsquema) throws Exception {

        if (funcionEsquema.isEmpty()) {
            throw new ResourceNotFoundException(ShowingErrorCatalog.DOMAIN_SHOWING_ENTITY_FUNCTION_SCHEMA_NOT_FOUND);
        }
    }

    /**
     * Metodo para obtener la funcion de sillas de una funcion
     * 
     * @param funcion
     * @return
     */
    private String obtenerEsquema(Funcion funcion) {

        return distribucionRepo.obtenerEsquemaFuncion(funcion.getCodigo());
    }

    /**
     * Metodo para reemplazar los datos de la disposicion de la funcion
     * 
     * @param esquema
     * @param funcionEsquema
     */
    private void reemplazarDatos(String esquema, FuncionEsquema funcionEsquema) {

        // Convertir el string JSON a una matriz bidimensional de Strings
        String[][] matriz = gson.fromJson(esquema, String[][].class);

        // Iniciar conteo usando streams para procesar la matriz
        Map<String, Integer> conteo = Arrays.stream(matriz)    // Convierte la matriz en stream
                .flatMap(Arrays::stream)                       // Aplana la matriz a un arreglo
                .filter(s -> s != null && !s.trim().isEmpty()) // Filtra valores nulos y vacíos
                .collect(Collectors.groupingBy(                // Agrupa los elementos
                        Function.identity(),                   // Usa el valor como clave
                        Collectors.collectingAndThen(          // Transforma el resultado
                        Collectors.counting(),                 // Cuenta ocurrencias
                        Long::intValue)));                     // Conversion de datos

        // Asinar el conteo de las sillas en mantenimiento de la funcion
        funcionEsquema.setMantenimiento(conteo.getOrDefault("M", 0));
        // Asignar el conteo de las sillas disponibles de la funcion
        funcionEsquema.setDisponibles(conteo.getOrDefault("D", 0));
        // Asignar el conteo de las sillas ocupadas de la funcion
        funcionEsquema.setOcupadas(conteo.getOrDefault("O", 0));
        // Asignar el esquema temporal de la funcion
        funcionEsquema.setEsquemaTemporal(gson.toJson(matriz));
    }

    /**
     * Metodo para comprobar la presencia de las relaciones del funcionEsquema
     * @param funcionEsquema
     * @throws
     */
    private void comprobarConfirmacion(boolean confirmacion) {

        if (!confirmacion) {
            throw new RuntimeException("La eliminación no fue confirmada");
        }
   }

    /**
     * Método para cargar la función real asociada al esquema.
     * @param funcionCodigo
     * @return función gestionada por JPA
     */
    private Funcion cargarFuncion(Integer funcionCodigo) throws Exception {

        return funcionRepo.findById(funcionCodigo)
                .orElseThrow(() -> new ResourceNotFoundException(ShowingErrorCatalog.DOMAIN_SHOWING_ENTITY_FUNCTION_NOT_FOUND));
    }

    // !SECTION
    // SECTION: Implementacion de servicios

    // 1️⃣ Funcion del Administrador

    @Override
    public FuncionEsquemaResponse registrar(FuncionEsquemaRequest request) throws Exception { 
        
        FuncionEsquema funcionEsquema = funcionEsquemaMapper.toEntity(request);
        funcionEsquema.setFuncion(cargarFuncion(request.getFuncionCodigo()));

        reemplazarDatos(obtenerEsquema(funcionEsquema.getFuncion()), funcionEsquema);

        return funcionEsquemaMapper.toResponse(funcionEsquemaRepo.save(funcionEsquema));
    }

    @Override
    public FuncionEsquemaResponse actualizar(FuncionEsquemaRequest request) throws Exception { 
        
        Optional<FuncionEsquema> existente = funcionEsquemaRepo.findById(request.getCodigo());
        validarExiste(existente);

        FuncionEsquema actual = existente.get();
        actual.setEsquemaTemporal(request.getEsquemaTemporal());
        actual.setOcupadas(request.getOcupadas());
        actual.setDisponibles(request.getDisponibles());
        actual.setMantenimiento(request.getMantenimiento());

        reemplazarDatos(actual.getEsquemaTemporal(), actual);

        return funcionEsquemaMapper.toResponse(funcionEsquemaRepo.save(actual));
    }

    @Override
    public void eliminar(Integer codigo, boolean confirmacion) throws Exception { 
        
        comprobarConfirmacion(confirmacion);

        Optional<FuncionEsquema> buscado = funcionEsquemaRepo.findById(codigo);
        validarExiste(buscado);
        funcionEsquemaRepo.delete(buscado.get());
    }

    // Review: En este caso se utiliza una clase de validacion para obtener el codigo de la funcionEsquema usando las anotaciones para validar

    @Override
    public Optional<FuncionEsquemaResponse> obtener(Integer codigo) throws Exception {

        Optional<FuncionEsquema> buscado = funcionEsquemaRepo.findById(codigo);

        validarExiste(buscado);

        return buscado.map(funcionEsquemaMapper::toResponse);
    }

    @Override
    public List<FuncionEsquemaResponse> listar() { return funcionEsquemaMapper.toResponseList(funcionEsquemaRepo.findAll()); }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FuncionEsquemaResponse> listarPaginado(FuncionEsquemaFiltro filtro, Pageable pageable) {

        Specification<FuncionEsquema> especificacion =
                FuncionEsquemaSpecifications.funcion(filtro.funcion());

        Page<FuncionEsquema> pagina = funcionEsquemaRepo.findAll(especificacion, pageable);
        return PageResponse.from(pagina.map(funcionEsquemaMapper::toResponse));
    }
    // !SECTION
}
