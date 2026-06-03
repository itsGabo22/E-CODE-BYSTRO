package com.ecodebystro.presentation.controller;

import com.ecodebystro.application.service.CatalogoService;
import com.ecodebystro.presentation.dto.response.CategoriaResponseDTO;
import com.ecodebystro.presentation.dto.response.ProductoResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador publico del menu del restaurante.
 * No requiere autenticacion JWT.
 */
@RestController
@RequestMapping("/api/menu")
@RequiredArgsConstructor
@Tag(name = "Menu", description = "Menu publico del restaurante — no requiere autenticacion")
public class MenuController {

    private final CatalogoService catalogoService;

    /**
     * Obtiene todas las categorias activas del restaurante.
     *
     * @return lista de categorias activas
     */
    @Operation(summary = "Listar categorias activas",
            description = "Retorna todas las categorias que estan activas en el restaurante")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Categorias obtenidas exitosamente",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = CategoriaResponseDTO.class))))
    })
    @GetMapping("/categorias")
    public ResponseEntity<List<CategoriaResponseDTO>> obtenerCategorias() {
        return ResponseEntity.ok(catalogoService.obtenerCategorias());
    }

    /**
     * Obtiene todos los productos disponibles (no agotados) agrupados por categoria.
     *
     * @return mapa de categoria a lista de productos
     */
    @Operation(summary = "Obtener menu completo",
            description = "Retorna todos los productos disponibles agrupados por categoria")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Menu obtenido exitosamente")
    })
    @GetMapping("/productos")
    public ResponseEntity<Map<String, List<ProductoResponseDTO>>> obtenerProductos() {
        return ResponseEntity.ok(catalogoService.obtenerMenuCompleto());
    }

    /**
     * Obtiene los productos disponibles de una categoria especifica.
     *
     * @param categoriaId identificador de la categoria
     * @return productos no agotados de la categoria
     */
    @Operation(summary = "Productos por categoria",
            description = "Retorna los productos disponibles de una categoria especifica")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Productos obtenidos exitosamente",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = ProductoResponseDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Categoria no encontrada")
    })
    @GetMapping("/productos/{categoriaId}")
    public ResponseEntity<List<ProductoResponseDTO>> obtenerProductosPorCategoria(
            @Parameter(description = "ID de la categoria", example = "1")
            @PathVariable Long categoriaId) {
        return ResponseEntity.ok(catalogoService.obtenerProductosPorCategoria(categoriaId));
    }
}
