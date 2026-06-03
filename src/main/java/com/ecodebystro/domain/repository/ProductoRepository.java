package com.ecodebystro.domain.repository;

import com.ecodebystro.domain.model.menu.Categoria;
import com.ecodebystro.domain.model.menu.Producto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Puerto de persistencia para productos.
 */
public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /**
     * Lista productos disponibles de una categoria.
     *
     * @param categoria categoria consultada
     * @return productos no agotados
     */
    List<Producto> findByCategoriaAndAgotadoFalse(Categoria categoria);

    /**
     * Lista todos los productos visibles en menu publico.
     *
     * @return productos no agotados
     */
    List<Producto> findAllByAgotadoFalse();

    /**
     * Actualiza el estado de stock de un producto.
     *
     * @param id identificador del producto
     * @param agotado nuevo estado de agotamiento
     * @return cantidad de filas actualizadas
     */
    @Modifying
    @Query("update Producto p set p.agotado = :agotado where p.id = :id")
    int actualizarStock(@Param("id") Long id, @Param("agotado") Boolean agotado);
}
