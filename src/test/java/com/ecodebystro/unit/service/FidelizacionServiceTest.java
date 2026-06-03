package com.ecodebystro.unit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecodebystro.application.service.FidelizacionService;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.util.LoyaltyCalculator;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FidelizacionServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private FidelizacionService fidelizacionService;

    @Test
    void testAcumularPuntosComensalRegistrado() {
        // Arrange
        Long comensalId = 1L;
        Double monto = 20000.0; // 20 points
        Comensal comensal = Comensal.builder()
                .id(comensalId)
                .esInvitado(false)
                .puntosLoyalty(10)
                .build();

        when(usuarioRepository.findById(comensalId)).thenReturn(Optional.of(comensal));
        when(usuarioRepository.acumularPuntos(comensalId, 20)).thenReturn(1);

        // Act
        fidelizacionService.acumularPuntos(comensalId, monto);

        // Assert
        verify(usuarioRepository).acumularPuntos(comensalId, 20);
    }

    @Test
    void testAcumularPuntosComensalInvitado() {
        // Arrange
        Long comensalId = 1L;
        Double monto = 15500.0;
        Comensal comensal = Comensal.builder()
                .id(comensalId)
                .esInvitado(true)
                .puntosLoyalty(0)
                .build();

        when(usuarioRepository.findById(comensalId)).thenReturn(Optional.of(comensal));

        // Act
        fidelizacionService.acumularPuntos(comensalId, monto);

        // Assert
        verify(usuarioRepository, never()).acumularPuntos(comensalId, 15);
    }

    @Test
    void testAcumularPuntosMontoInvalido() {
        // Arrange
        Long comensalId = 1L;
        Double monto = 500.0; // Less than 1000 -> 0 points
        Comensal comensal = Comensal.builder()
                .id(comensalId)
                .esInvitado(false)
                .puntosLoyalty(10)
                .build();

        when(usuarioRepository.findById(comensalId)).thenReturn(Optional.of(comensal));

        // Act
        fidelizacionService.acumularPuntos(comensalId, monto);

        // Assert
        verify(usuarioRepository, never()).acumularPuntos(comensalId, 0);
    }

    @Test
    void testAcumularPuntosFallaRepository() {
        // Arrange
        Long comensalId = 1L;
        Double monto = 5000.0; // 5 points
        Comensal comensal = Comensal.builder()
                .id(comensalId)
                .esInvitado(false)
                .puntosLoyalty(10)
                .build();

        when(usuarioRepository.findById(comensalId)).thenReturn(Optional.of(comensal));
        when(usuarioRepository.acumularPuntos(comensalId, 5)).thenReturn(0); // 0 records updated

        // Act & Assert
        assertThrows(DominioException.class, () -> fidelizacionService.acumularPuntos(comensalId, monto));
    }

    @Test
    void testObtenerPuntosComensal() {
        // Arrange
        Long comensalId = 1L;
        Comensal comensal = Comensal.builder()
                .id(comensalId)
                .puntosLoyalty(150)
                .build();

        when(usuarioRepository.findById(comensalId)).thenReturn(Optional.of(comensal));

        // Act
        Integer puntos = fidelizacionService.obtenerPuntos(comensalId);

        // Assert
        assertEquals(150, puntos);
    }

    @Test
    void testLoyaltyCalculatorMath() {
        assertEquals(1, LoyaltyCalculator.calcular(1000.0));
        assertEquals(0, LoyaltyCalculator.calcular(999.0));
        assertEquals(1, LoyaltyCalculator.calcular(1500.0));
        assertEquals(15, LoyaltyCalculator.calcular(15500.0));
        assertEquals(0, LoyaltyCalculator.calcular(0.0));
        assertEquals(0, LoyaltyCalculator.calcular(null));
        assertEquals(0, LoyaltyCalculator.calcular(-100.0));
        assertEquals(15000.0, LoyaltyCalculator.puntosToPesos(15));
    }
}
