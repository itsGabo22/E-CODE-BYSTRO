package com.ecodebystro.application.service;

import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.domain.model.usuario.Comensal;
import com.ecodebystro.domain.repository.UsuarioRepository;
import com.ecodebystro.util.LoyaltyCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class FidelizacionService {

    private final UsuarioRepository usuarioRepository;

    /**
     * Acumula puntos de fidelidad para comensales registrados.
     *
     * @param comensalId identificador de comensal
     * @param montoPagado monto pagado en COP
     */
    public void acumularPuntos(Long comensalId, Double montoPagado) {
        Comensal comensal = obtenerComensal(comensalId);
        if (Boolean.TRUE.equals(comensal.getEsInvitado())) {
            return;
        }
        int puntos = calcularPuntos(montoPagado);
        if (puntos <= 0) {
            return;
        }
        int actualizados = usuarioRepository.acumularPuntos(comensalId, puntos);
        if (actualizados == 0) {
            throw new DominioException("No fue posible acumular puntos");
        }
        log.info("Acumulados {} puntos para comensal {}", puntos, comensalId);
    }

    /**
     * Obtiene puntos actuales de un comensal.
     *
     * @param comensalId identificador de comensal
     * @return puntos de loyalty
     */
    @Transactional(readOnly = true)
    public Integer obtenerPuntos(Long comensalId) {
        return obtenerComensal(comensalId).getPuntosLoyalty();
    }

    /**
     * Calcula puntos por monto.
     *
     * @param monto monto pagado
     * @return puntos calculados
     */
    public static int calcularPuntos(Double monto) {
        return LoyaltyCalculator.calcular(monto);
    }

    private Comensal obtenerComensal(Long comensalId) {
        return usuarioRepository.findById(comensalId)
                .filter(Comensal.class::isInstance)
                .map(Comensal.class::cast)
                .orElseThrow(() -> new DominioException("Comensal no encontrado"));
    }
}
