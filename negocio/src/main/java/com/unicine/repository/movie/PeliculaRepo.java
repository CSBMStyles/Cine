package com.unicine.repository.movie;

import com.unicine.entity.movie.Pelicula;
import com.unicine.enums.movie.EstadoPelicula;
import com.unicine.transfer.dto.response.PeliculaHorarioResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface PeliculaRepo extends JpaRepository<Pelicula, Integer>, JpaSpecificationExecutor<Pelicula> {
    
// Note: En la creacion del repositorio se extiende de jpa repository, se le pasa la entidad y el tipo de dato de la llave primaria

    // Review: La razón de esta variable es para evitar escribir el nombre completo de la clase en la consulta es inutil para una sola consulta para para varios DTO es util
    String direccion = "com.unicine.transfer.dto.response";

    /**
     * Consulta para obtener una pelicula por su nombre
     * @param atributo: nombre de la pelicula
     * @return pelicula
     */
    @Query("select p from Pelicula p where p.nombre = :nombrePelicula")
    Optional<Pelicula> obtenerPeliculaNombre(String nombrePelicula);

    /**
     * Consulta para obtener una pelicula por su nombre excluyendo el que esta presente
     * @param atributo: nombre de la pelicula
     * @return pelicula
     */
    @Query("select p from Pelicula p where p.nombre = :nombrePelicula and p.codigo != :codigoPelicula")
    Optional<Pelicula> obtenerNombreExcluido(String nombrePelicula, Integer codigoPelicula);

    /**
     * Consulta para obtener una pelicula por su nombre
     * @param atributo: nombre de la pelicula
     * @return pelicula
     */
    @Query("select p from Pelicula p where p.nombre like concat('%',:nombre,'%')")
    List<Pelicula> buscarNombres(String nombre);

    /**
     * Consulta para obtener una pelicula de una funcion por su codigo
     * @param atributo: codigo de la pelicula
     * @return pelicula
     */
    @Query("select f.pelicula from Funcion f where  f.codigo = :codigoPelicula")
    Optional<Pelicula> obtenerPeliculaFuncion(Integer codigoPelicula);

    /**
     * Consulta para obtener las peliculas de una funcion por su nombre
     * @param atributo: nombre del genero
     * @return lista de peliculas
     */
    @Query("select p, f from Pelicula p left join p.funciones f where p.nombre like concat('%',:nombre,'%') ")
    List<Object[]> buscarPeliculasFuncion(String nombre);

    /**
     * Consulta para obtener las peliculas de una funcion a partir de su fecha en el horario
     * @param atributo: codigo de la pelicula, fecha del horario
     * @return lista de elementos con nombre de la pelicula, codigo de la funcion y horario
     */
    @Query("select p.nombre, f.codigo, h from Funcion f join f.horario h join f.pelicula p where p.codigo = :codigoPelicula and function('DATE', h.fechaInicio) = :fecha")
    List<Object[]> obtenerPeliculaFecha(Integer codigoPelicula, LocalDate fecha);

    /**
     * Consulta para obtener las peliculas de una ciudad y estado
     * @param atributo: codigo de la ciudad, estado de la pelicula
     * @return lista de peliculas
     */
    @Query("select distinct pd.pelicula from PeliculaDisposicion pd where pd.ciudad.codigo = :codigoCiudad and pd.estadoPelicula = :estadoPelicula")
    List<Pelicula> listarPeliculasCuidadEstado(Integer codigoCiudad, EstadoPelicula estadoPelicula);

    /**
     * - Consulta para obtener las peliculas de una ciudad apartir de su nombre
     * @param atributo: codigo de la ciudad
     * @return lista de peliculas
     */
    @Query("select distinct f.pelicula from Funcion f where f.pelicula.nombre like concat('%',:nombrePelicula,'%') and f.sala.teatro.ciudad.codigo = :codigoCiudad")
    List<Pelicula> listarPeliculasNombreCuidad(String nombrePelicula, Integer codigoCiudad);

    /**
     * Consulta para obtener las peliculas de un estado
     * @param atributo: estado de la pelicula
     * @return lista de peliculas
     */
    @Query("select distinct pd.pelicula from PeliculaDisposicion pd where pd.estadoPelicula = :estadoPelicula")
    List<Pelicula> listarPeliculasEstado(EstadoPelicula estadoPelicula);

    /**
     * - Consulta para obtener los horarios y salas de una pelicula
     * @param atributo: codigo de la pelicula, codigo del teatro
     * @return lista del detalle que tiene: pelicula, horario, sala
     */
    @Query("select new " + direccion + ".PeliculaHorarioResponse( p.codigo, p.nombre, h.codigo, h.fechaInicio, h.fechaFin, s.codigo, s.nombre ) from Pelicula p join p.funciones f join f.horario h join f.sala s where p.codigo = :codigoPelicula and s.teatro.codigo = :codigoTeatro")
    List<PeliculaHorarioResponse> peliculaHorariosSalas(Integer codigoPelicula, Integer codigoTeatro);

    /**
     * Consulta para obtener la pelicula mas vista de una ciudad
     * @param atributo: codigo de la ciudad
     * @return lista de elementos con nombre de la pelicula y cantidad de funciones
     */
    @Query("select p.nombre, count(c) from Funcion f join f.compras c join f.pelicula p where f.sala.teatro.ciudad.codigo = :codigoCiudad group by p.nombre order by count(c) desc")
    List<Object[]> peliculaTaquilleraCiudad(Integer codigoCiudad);
}
