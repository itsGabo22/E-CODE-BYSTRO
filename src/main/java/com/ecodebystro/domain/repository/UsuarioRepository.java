package com.ecodebystro.domain.repository;

import com.ecodebystro.domain.model.usuario.Usuario;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.model.usuario.Staff;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Puerto de persistencia para usuarios del sistema.
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /**
     * Busca un usuario por correo electronico.
     *
     * @param email correo unico del usuario
     * @return usuario encontrado si existe
     */
    Optional<Usuario> findByEmail(String email);

    /**
     * Verifica si ya existe un usuario con el correo indicado.
     *
     * @param email correo a validar
     * @return true si el correo ya esta registrado
     */
    boolean existsByEmail(String email);

    /**
     * Busca usuarios por rol.
     *
     * @param rol rol funcional
     * @return usuarios del rol solicitado
     */
    List<Usuario> findByRol(Rol rol);

    /**
     * Busca miembros de staff por rol.
     *
     * @param rol rol de staff solicitado
     * @return staff del rol solicitado
     */
    @Query("select u from Usuario u where u.rol = :rol and u.rol <> com.ecodebystro.domain.enums.Rol.COMENSAL")
    List<Staff> findStaffByRol(@Param("rol") Rol rol);

    /**
     * Acumula puntos de fidelidad de forma atomica.
     *
     * @param comensalId identificador del comensal
     * @param puntos puntos a sumar
     * @return filas actualizadas
     */
    @Modifying
    @Query("""
            update Comensal c
            set c.puntosLoyalty = c.puntosLoyalty + :puntos
            where c.id = :comensalId and c.esInvitado = false
            """)
    int acumularPuntos(@Param("comensalId") Long comensalId, @Param("puntos") Integer puntos);

    /**
     * Busca meseros por su zona de atencion.
     *
     * @param zona zona de atencion
     * @return meseros asignados a la zona
     */
    @Query("select m from Mesero m where lower(m.zonaAtencion) = lower(:zona)")
    List<Usuario> findMeserosByZona(@Param("zona") String zona);
}
