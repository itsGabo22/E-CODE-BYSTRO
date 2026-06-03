package com.ecodebystro.integration;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecodebystro.BaseIntegrationTest;
import com.ecodebystro.application.service.CatalogoService;
import com.ecodebystro.presentation.dto.response.CategoriaResponseDTO;
import com.ecodebystro.presentation.dto.response.ProductoResponseDTO;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class MenuControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CatalogoService catalogoService;

    @Test
    void testObtenerCategorias() throws Exception {
        CategoriaResponseDTO cat = CategoriaResponseDTO.builder()
                .id(1L)
                .nombre("Bebidas")
                .descripcion("Refrescos y jugos")
                .activa(true)
                .build();

        when(catalogoService.obtenerCategorias()).thenReturn(List.of(cat));

        mockMvc.perform(get("/api/menu/categorias")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Bebidas"))
                .andExpect(jsonPath("$[0].descripcion").value("Refrescos y jugos"))
                .andExpect(jsonPath("$[0].activa").value(true));
    }

    @Test
    void testObtenerProductos() throws Exception {
        ProductoResponseDTO prod = ProductoResponseDTO.builder()
                .id(10L)
                .nombre("Limonada Natural")
                .precio(6500.0)
                .agotado(false)
                .build();

        Map<String, List<ProductoResponseDTO>> menu = new HashMap<>();
        menu.put("Bebidas", List.of(prod));

        when(catalogoService.obtenerMenuCompleto()).thenReturn(menu);

        mockMvc.perform(get("/api/menu/productos")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Bebidas[0].id").value(10))
                .andExpect(jsonPath("$.Bebidas[0].nombre").value("Limonada Natural"))
                .andExpect(jsonPath("$.Bebidas[0].precio").value(6500.0))
                .andExpect(jsonPath("$.Bebidas[0].agotado").value(false));
    }

    @Test
    void testObtenerProductosPorCategoria() throws Exception {
        ProductoResponseDTO prod = ProductoResponseDTO.builder()
                .id(20L)
                .nombre("Hamburguesa Clasica")
                .precio(18000.0)
                .agotado(false)
                .build();

        when(catalogoService.obtenerProductosPorCategoria(2L)).thenReturn(List.of(prod));

        mockMvc.perform(get("/api/menu/productos/2")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20))
                .andExpect(jsonPath("$[0].nombre").value("Hamburguesa Clasica"))
                .andExpect(jsonPath("$[0].precio").value(18000.0))
                .andExpect(jsonPath("$[0].agotado").value(false));
    }
}
