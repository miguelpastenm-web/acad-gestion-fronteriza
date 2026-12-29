package com.duoc.sgf.ms_auth;

import com.duoc.sgf.ms_auth.controller.AuthController;
import com.duoc.sgf.ms_auth.controller.handler.ApiExceptionHandler;
import com.duoc.sgf.ms_auth.model.Usuario;
import com.duoc.sgf.ms_auth.model.mapper.AuthMapper;
import com.duoc.sgf.ms_auth.repository.UsuarioRepository;
import com.duoc.sgf.ms_auth.service.CustomUserDetailsService;
import com.duoc.sgf.ms_auth.service.JwtService;
import com.duoc.sgf.ms_auth.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthLoginTest {

    private static final String MENSAJE = "Usuario o contraseña incorrectos";

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private AuthMapper authMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(new CustomUserDetailsService(usuarioRepository));
        provider.setPasswordEncoder(passwordEncoder);

        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", "clave-ficticia-solo-para-pruebas-unitarias");
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 60_000L);

        AuthServiceImpl authService = new AuthServiceImpl(
                new ProviderManager(provider), usuarioRepository, jwtService, authMapper, passwordEncoder);

        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void login_debeResponder401CuandoLaContrasenaEsIncorrecta() throws Exception {
        when(usuarioRepository.findByUsername("agente")).thenReturn(Optional.of(crearUsuario()));

        login("agente", "otra-clave")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value(MENSAJE))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void login_debeResponderLoMismoCuandoElUsuarioNoExiste() throws Exception {
        when(usuarioRepository.findByUsername("nadie")).thenReturn(Optional.empty());

        login("nadie", "clave-correcta")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value(MENSAJE))
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void login_debeEntregarTokenCuandoLasCredencialesSonCorrectas() throws Exception {
        when(usuarioRepository.findByUsername("agente")).thenReturn(Optional.of(crearUsuario()));

        login("agente", "clave-correcta")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void login_debeResponder400CuandoFaltanDatos() throws Exception {
        login("", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.username").exists())
                .andExpect(jsonPath("$.details.password").exists());
    }

    @Test
    void login_debeResponder500CuandoFallaLaBaseDeDatos() throws Exception {
        when(usuarioRepository.findByUsername("agente")).thenThrow(new IllegalStateException("base caída"));

        login("agente", "clave-correcta")
                .andExpect(status().isInternalServerError());
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    private Usuario crearUsuario() {
        return Usuario.builder()
                .id(1L)
                .username("agente")
                .password(passwordEncoder.encode("clave-correcta"))
                .activo(true)
                .roles(Set.of("ROLE_BORDER_AGENT"))
                .build();
    }
}
