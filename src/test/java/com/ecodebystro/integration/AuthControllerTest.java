package com.ecodebystro.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecodebystro.BaseIntegrationTest;
import com.ecodebystro.application.service.AuthService;
import com.ecodebystro.domain.enums.Rol;
import com.ecodebystro.domain.exception.DominioException;
import com.ecodebystro.presentation.dto.request.LoginRequestDTO;
import com.ecodebystro.presentation.dto.request.RegisterRequestDTO;
import com.ecodebystro.presentation.dto.response.AuthResponseDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

class AuthControllerTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @Test
    void testLoginExitoso() throws Exception {
        LoginRequestDTO request = LoginRequestDTO.builder()
                .email("admin@bystro.com")
                .password("secure123")
                .build();

        AuthResponseDTO response = AuthResponseDTO.builder()
                .token("mocked-jwt-token")
                .userId(1L)
                .rol(Rol.ADMIN)
                .nombre("Admin User")
                .build();

        when(authService.login(any(LoginRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mocked-jwt-token"))
                .andExpect(jsonPath("$.rol").value("ADMIN"))
                .andExpect(jsonPath("$.nombre").value("Admin User"));
    }

    @Test
    void testLoginValidationFailed() throws Exception {
        LoginRequestDTO request = LoginRequestDTO.builder()
                .email("not-an-email")
                .password("")
                .build();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error de validacion en los campos enviados"));
    }

    @Test
    void testRegisterExitoso() throws Exception {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .nombre("Gabriel Tester")
                .email("gabriel@bystro.com")
                .password("pass123")
                .rol(Rol.COMENSAL)
                .build();

        AuthResponseDTO response = AuthResponseDTO.builder()
                .token("mocked-jwt-token-register")
                .userId(2L)
                .rol(Rol.COMENSAL)
                .nombre("Gabriel Tester")
                .build();

        when(authService.registrar(any(RegisterRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("mocked-jwt-token-register"))
                .andExpect(jsonPath("$.rol").value("COMENSAL"))
                .andExpect(jsonPath("$.nombre").value("Gabriel Tester"));
    }

    @Test
    void testRegisterEmailDuplicado() throws Exception {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .nombre("Gabriel Tester")
                .email("gabriel@bystro.com")
                .password("pass123")
                .rol(Rol.COMENSAL)
                .build();

        when(authService.registrar(any(RegisterRequestDTO.class)))
                .thenThrow(new DominioException("El email ya se encuentra registrado"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El email ya se encuentra registrado"));
    }
}
