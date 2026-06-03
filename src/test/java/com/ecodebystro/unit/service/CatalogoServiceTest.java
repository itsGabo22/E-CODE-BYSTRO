package com.ecodebystro.unit.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.ecodebystro.application.mapper.ProductoMapper;
import com.ecodebystro.application.service.CatalogoService;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.menu.Categoria;
import com.ecodebystro.domain.model.menu.Producto;
import com.ecodebystro.domain.repository.CategoriaRepository;
import com.ecodebystro.domain.repository.ProductoRepository;
import com.ecodebystro.presentation.dto.response.CategoriaResponseDTO;
import com.ecodebystro.presentation.dto.response.ProductoResponseDTO;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CatalogoServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private ProductoMapper productoMapper;

    @InjectMocks
    private CatalogoService catalogoService;

    @Test
    void testObtenerCategorias() {
        Categoria cat = Categoria.builder().activa(true).nombre("Bebidas").build();
        when(categoriaRepository.findAllByActivaTrue()).thenReturn(List.of(cat));
        
        CategoriaResponseDTO dto = CategoriaResponseDTO.builder().nombre("Bebidas").build();
        when(productoMapper.categoriaToResponseDTO(cat)).thenReturn(dto);

        List<CategoriaResponseDTO> result = catalogoService.obtenerCategorias();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Bebidas", result.get(0).getNombre());
    }

    @Test
    void testObtenerProductosPorCategoriaExitoso() {
        Categoria cat = Categoria.builder().activa(true).nombre("Bebidas").build();
        cat.setId(1L);

        Producto prod = Producto.builder().nombre("Coca-cola").categoria(cat).agotado(false).build();

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(cat));
        when(productoRepository.findByCategoriaAndAgotadoFalse(cat)).thenReturn(List.of(prod));

        ProductoResponseDTO dto = ProductoResponseDTO.builder().nombre("Coca-cola").categoriaId(1L).build();
        when(productoMapper.listToResponseDTO(any())).thenReturn(List.of(dto));

        List<ProductoResponseDTO> result = catalogoService.obtenerProductosPorCategoria(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Coca-cola", result.get(0).getNombre());
    }

    @Test
    void testObtenerProductosPorCategoriaNoEncontrada() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(DominioException.class, () -> catalogoService.obtenerProductosPorCategoria(99L));
    }

    @Test
    void testObtenerMenuCompleto() {
        Categoria cat = Categoria.builder().activa(true).nombre("Bebidas").build();
        cat.setId(1L);

        Producto prod = Producto.builder().nombre("Coca-cola").categoria(cat).agotado(false).build();

        when(productoRepository.findAllByAgotadoFalse()).thenReturn(List.of(prod));

        ProductoResponseDTO dto = ProductoResponseDTO.builder().nombre("Coca-cola").categoriaNombre("Bebidas").build();
        when(productoMapper.toResponseDTO(prod)).thenReturn(dto);

        Map<String, List<ProductoResponseDTO>> menu = catalogoService.obtenerMenuCompleto();

        assertNotNull(menu);
        assertTrue(menu.containsKey("Bebidas"));
        assertEquals(1, menu.get("Bebidas").size());
        assertEquals("Coca-cola", menu.get("Bebidas").get(0).getNombre());
    }

    @Test
    void testActualizarDisponibilidadExitosa() {
        when(productoRepository.actualizarStock(1L, true)).thenReturn(1);

        assertDoesNotThrow(() -> catalogoService.actualizarDisponibilidad(1L, true));
        verify(productoRepository).actualizarStock(1L, true);
    }

    @Test
    void testActualizarDisponibilidadNoEncontrada() {
        when(productoRepository.actualizarStock(99L, true)).thenReturn(0);

        assertThrows(DominioException.class, () -> catalogoService.actualizarDisponibilidad(99L, true));
    }
}
