package com.ecodebystro.application.service;

import com.ecodebystro.application.mapper.ProductoMapper;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.menu.Categoria;
import com.ecodebystro.domain.repository.CategoriaRepository;
import com.ecodebystro.domain.repository.ProductoRepository;
import com.ecodebystro.presentation.dto.response.CategoriaResponseDTO;
import com.ecodebystro.presentation.dto.response.ProductoResponseDTO;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogoService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final ProductoMapper productoMapper;

    /**
     * Obtiene categorias activas.
     *
     * @return categorias disponibles
     */
    public List<CategoriaResponseDTO> obtenerCategorias() {
        return categoriaRepository.findAllByActivaTrue().stream()
                .map(productoMapper::categoriaToResponseDTO)
                .toList();
    }

    /**
     * Obtiene productos disponibles de una categoria.
     *
     * @param categoriaId identificador de categoria
     * @return productos no agotados
     */
    public List<ProductoResponseDTO> obtenerProductosPorCategoria(Long categoriaId) {
        Categoria categoria = categoriaRepository.findById(categoriaId)
                .orElseThrow(() -> new DominioException("Categoria no encontrada"));
        return productoMapper.listToResponseDTO(productoRepository.findByCategoriaAndAgotadoFalse(categoria));
    }

    /**
     * Obtiene menu publico agrupado por categoria.
     *
     * @return mapa categoria-productos
     */
    public Map<String, List<ProductoResponseDTO>> obtenerMenuCompleto() {
        return productoRepository.findAllByAgotadoFalse().stream()
                .filter(producto -> producto.getCategoria() != null && Boolean.TRUE.equals(producto.getCategoria().getActiva()))
                .collect(Collectors.groupingBy(
                        producto -> producto.getCategoria().getNombre(),
                        Collectors.mapping(productoMapper::toResponseDTO, Collectors.toList())
                ));
    }

    /**
     * Actualiza disponibilidad de un producto.
     *
     * @param productoId identificador de producto
     * @param agotado nuevo estado
     */
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','COCINERO')")
    public void actualizarDisponibilidad(Long productoId, Boolean agotado) {
        int actualizados = productoRepository.actualizarStock(productoId, agotado);
        if (actualizados == 0) {
            throw new DominioException("Producto no encontrado");
        }
    }
}
