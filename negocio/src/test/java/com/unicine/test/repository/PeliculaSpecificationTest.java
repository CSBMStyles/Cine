package com.unicine.test.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.jdbc.Sql;

import com.unicine.entity.movie.Pelicula;
import com.unicine.enums.movie.GeneroPelicula;
import com.unicine.repository.movie.PeliculaRepo;
import com.unicine.repository.movie.PeliculaSpecifications;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PeliculaSpecificationTest {

    @Autowired
    private PeliculaRepo peliculaRepo;

    @Test
    @Sql("classpath:dataset.sql")
    void filtraPorNombreSinImportarMayusculas() {
        Page<Pelicula> pagina = peliculaRepo.findAll(
                PeliculaSpecifications.nombre("pinocho"),
                PageRequest.of(0, 10));

        assertThat(pagina.getContent())
                .extracting(Pelicula::getNombre)
                .containsExactly("Pinocho");
    }

    @Test
    @Sql("classpath:dataset.sql")
    void filtraPorGenero() {
        Page<Pelicula> pagina = peliculaRepo.findAll(
                PeliculaSpecifications.genero(GeneroPelicula.COMEDIA),
                PageRequest.of(0, 10));

        assertThat(pagina.getContent())
                .extracting(Pelicula::getCodigo)
                .containsExactlyInAnyOrder(1, 2);
    }

    @Test
    @Sql("classpath:dataset.sql")
    void filtraPorCiudad() {
        Page<Pelicula> pagina = peliculaRepo.findAll(
                PeliculaSpecifications.ciudad(1),
                PageRequest.of(0, 10));

        assertThat(pagina.getContent())
                .extracting(Pelicula::getCodigo)
                .contains(1, 2, 3, 4);
    }

    @Test
    @Sql("classpath:dataset.sql")
    void filtraPorEdadEIncluyePeliculasSinRestriccion() {
        Page<Pelicula> pagina = peliculaRepo.findAll(
                PeliculaSpecifications.restriccionEdad(12),
                PageRequest.of(0, 10));

        assertThat(pagina.getContent()).isNotEmpty();
        assertThat(pagina.getContent())
                .allMatch(pelicula -> pelicula.getRestriccionEdad() == null
                        || pelicula.getRestriccionEdad() <= 12);
    }
}
