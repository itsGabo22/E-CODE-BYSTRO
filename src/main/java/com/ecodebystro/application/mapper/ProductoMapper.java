package com.ecodebystro.application.mapper;

import com.ecodebystro.domain.model.menu.Categoria;
import com.ecodebystro.domain.model.menu.Producto;
import com.ecodebystro.presentation.dto.response.CategoriaResponseDTO;
import com.ecodebystro.presentation.dto.response.ProductoResponseDTO;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProductoMapper {

    /**
     * Convierte categoria a DTO.
     *
     * @param categoria categoria origen
     * @return DTO de categoria
     */
    CategoriaResponseDTO categoriaToResponseDTO(Categoria categoria);

    /**
     * Convierte producto a DTO publico.
     *
     * @param producto producto origen
     * @return DTO de producto
     */
    @Mapping(target = "categoriaId", source = "categoria.id")
    @Mapping(target = "categoriaNombre", source = "categoria.nombre")
    ProductoResponseDTO toResponseDTO(Producto producto);

    /**
     * Convierte lista de productos a DTOs.
     *
     * @param productos productos origen
     * @return DTOs de productos
     */
    List<ProductoResponseDTO> listToResponseDTO(List<Producto> productos);
}
