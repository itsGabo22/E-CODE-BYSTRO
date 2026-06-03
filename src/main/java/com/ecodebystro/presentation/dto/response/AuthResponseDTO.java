package com.ecodebystro.presentation.dto.response;

import com.ecodebystro.domain.enums.Rol;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponseDTO {

    private String token;
    private Long expiresIn;
    private Long userId;
    private Rol rol;
    private String nombre;
}
