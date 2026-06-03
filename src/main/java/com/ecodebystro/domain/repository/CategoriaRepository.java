package com.ecodebystro.domain.repository;

import com.ecodebystro.domain.model.menu.Categoria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Puerto de persistencia para categorias del menu.
 */
public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    /**
     * Obtiene categorias activas para el menu publico.
     *
     * @return categorias activas
     */
    List<Categoria> findAllByActivaTrue();
}
