package com.duoc.sgf.ms_users;

import com.duoc.sgf.ms_users.config.OpenApiConfig;
import com.duoc.sgf.ms_users.config.SecurityConfig;
import com.duoc.sgf.ms_users.controller.UserController;
import com.duoc.sgf.ms_users.controller.handler.ApiExceptionHandler;
import com.duoc.sgf.ms_users.model.User;
import com.duoc.sgf.ms_users.model.dto.ErrorResponseDto;
import com.duoc.sgf.ms_users.model.dto.UserRequestDto;
import com.duoc.sgf.ms_users.model.dto.UserResponseDto;
import com.duoc.sgf.ms_users.model.mapper.UserMapper;
import com.duoc.sgf.ms_users.repository.UserRepository;
import com.duoc.sgf.ms_users.service.UserService;
import com.duoc.sgf.ms_users.service.impl.UserServiceImpl;
import io.swagger.v3.oas.models.OpenAPI;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.SpringApplication;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserCoverageTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper mapper;

    @Mock
    private UserService userService;

    @InjectMocks
    private UserServiceImpl userServiceImpl;

    @InjectMocks
    private UserController userController;

    @Test
    void findAll_debeRetornarListaDeUsuarios() {
        User user = crearUsuario(1L, "ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userRepository.findAll()).thenReturn(List.of(user));
        when(mapper.toDto(user)).thenReturn(response);

        List<UserResponseDto> resultado = userServiceImpl.findAll();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getId());
        assertEquals("ACTIVO", resultado.get(0).getStatus());

        verify(userRepository).findAll();
        verify(mapper).toDto(user);
    }

    @Test
    void findAll_debeRetornarListaVaciaCuandoNoHayUsuarios() {
        when(userRepository.findAll()).thenReturn(List.of());

        List<UserResponseDto> resultado = userServiceImpl.findAll();

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());

        verify(userRepository).findAll();
        verify(mapper, never()).toDto(any());
    }

    @Test
    void findById_debeRetornarUsuarioCuandoExiste() {
        User user = crearUsuario(1L, "ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(mapper.toDto(user)).thenReturn(response);

        UserResponseDto resultado = userServiceImpl.findById(1L);

        assertEquals(1L, resultado.getId());
        assertEquals("Sebastian", resultado.getName());
        assertEquals("ACTIVO", resultado.getStatus());

        verify(userRepository).findById(1L);
        verify(mapper).toDto(user);
    }

    @Test
    void findById_debeLanzarNotFoundCuandoNoExiste() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userServiceImpl.findById(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Usuario no encontrado", ex.getReason());

        verify(userRepository).findById(99L);
        verify(mapper, never()).toDto(any());
    }

    @Test
    void findByRut_debeRetornarUsuarioCuandoExiste() {
        User user = crearUsuario(1L, "ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userRepository.findByRut("11111111-1")).thenReturn(Optional.of(user));
        when(mapper.toDto(user)).thenReturn(response);

        UserResponseDto resultado = userServiceImpl.findByRut("11111111-1");

        assertEquals("11111111-1", resultado.getRut());
        assertEquals("Sebastian", resultado.getName());

        verify(userRepository).findByRut("11111111-1");
        verify(mapper).toDto(user);
    }

    @Test
    void findByRut_debeLanzarNotFoundCuandoNoExiste() {
        when(userRepository.findByRut("99999999-9")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userServiceImpl.findByRut("99999999-9"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Usuario no encontrado", ex.getReason());

        verify(userRepository).findByRut("99999999-9");
        verify(mapper, never()).toDto(any());
    }

    @Test
    void findByRole_debeBuscarConRolEnMayusculas() {
        User user = crearUsuario(1L, "ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userRepository.findByRole("ADMIN")).thenReturn(List.of(user));
        when(mapper.toDto(user)).thenReturn(response);

        List<UserResponseDto> resultado = userServiceImpl.findByRole("admin");

        assertEquals(1, resultado.size());
        assertEquals("ADMIN", resultado.get(0).getRole());

        verify(userRepository).findByRole("ADMIN");
    }

    @Test
    void create_debeCrearUsuarioCorrectamente() {
        UserRequestDto request = crearRequest("activo");
        User entity = crearUsuario(null, null);
        User saved = crearUsuario(1L, "ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userRepository.existsByRut("11111111-1")).thenReturn(false);
        when(userRepository.existsByEmail("sebastian@test.cl")).thenReturn(false);
        when(mapper.toEntity(request)).thenReturn(entity);
        when(passwordEncoder.encode("123456")).thenReturn("password-encriptada");
        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        UserResponseDto resultado = userServiceImpl.create(request);

        assertEquals(1L, resultado.getId());
        assertEquals("ACTIVO", resultado.getStatus());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        assertEquals("password-encriptada", captor.getValue().getPassword());
        assertEquals("ADMIN", captor.getValue().getRole());
        assertEquals("ACTIVO", captor.getValue().getStatus());
    }

    @Test
    void create_debeUsarActivoCuandoEstadoEsNulo() {
        UserRequestDto request = crearRequest(null);
        User entity = crearUsuario(null, null);
        User saved = crearUsuario(1L, "ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userRepository.existsByRut("11111111-1")).thenReturn(false);
        when(userRepository.existsByEmail("sebastian@test.cl")).thenReturn(false);
        when(mapper.toEntity(request)).thenReturn(entity);
        when(passwordEncoder.encode("123456")).thenReturn("password-encriptada");
        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        UserResponseDto resultado = userServiceImpl.create(request);

        assertEquals("ACTIVO", resultado.getStatus());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("ACTIVO", captor.getValue().getStatus());
    }

    @Test
    void create_debeUsarActivoCuandoEstadoVieneEnBlanco() {
        UserRequestDto request = crearRequest("   ");
        User entity = crearUsuario(null, null);
        User saved = crearUsuario(1L, "ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userRepository.existsByRut("11111111-1")).thenReturn(false);
        when(userRepository.existsByEmail("sebastian@test.cl")).thenReturn(false);
        when(mapper.toEntity(request)).thenReturn(entity);
        when(passwordEncoder.encode("123456")).thenReturn("password-encriptada");
        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        UserResponseDto resultado = userServiceImpl.create(request);

        assertEquals("ACTIVO", resultado.getStatus());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("ACTIVO", captor.getValue().getStatus());
    }

    @Test
    void create_debeLanzarBadRequestCuandoRutDuplicado() {
        UserRequestDto request = crearRequest("ACTIVO");

        when(userRepository.existsByRut("11111111-1")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("Ya existe un usuario con ese RUT", ex.getReason());

        verify(userRepository, never()).existsByEmail(any());
        verify(userRepository, never()).save(any());
        verify(mapper, never()).toEntity(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoCorreoDuplicado() {
        UserRequestDto request = crearRequest("ACTIVO");

        when(userRepository.existsByRut("11111111-1")).thenReturn(false);
        when(userRepository.existsByEmail("sebastian@test.cl")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("Ya existe un usuario con ese correo", ex.getReason());

        verify(userRepository, never()).save(any());
        verify(mapper, never()).toEntity(any());
    }

    @Test
    void update_debeActualizarUsuarioCorrectamente() {
        UserRequestDto request = crearRequest("inactivo");
        request.setName("Carlos");
        request.setLastName("Rojas");
        request.setEmail("carlos@test.cl");
        request.setRole("operador");

        User existing = crearUsuario(1L, "ACTIVO");
        User saved = crearUsuario(1L, "INACTIVO");
        saved.setName("Carlos");
        saved.setLastName("Rojas");
        saved.setEmail("carlos@test.cl");
        saved.setRole("OPERADOR");

        UserResponseDto response = crearResponse(1L, "INACTIVO");
        response.setName("Carlos");
        response.setLastName("Rojas");
        response.setEmail("carlos@test.cl");
        response.setRole("OPERADOR");

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByRut("11111111-1")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("carlos@test.cl")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("123456")).thenReturn("password-encriptada");
        when(userRepository.save(existing)).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        UserResponseDto resultado = userServiceImpl.update(1L, request);

        assertEquals("Carlos", resultado.getName());
        assertEquals("OPERADOR", resultado.getRole());
        assertEquals("INACTIVO", resultado.getStatus());

        assertEquals("Carlos", existing.getName());
        assertEquals("Rojas", existing.getLastName());
        assertEquals("carlos@test.cl", existing.getEmail());
        assertEquals("password-encriptada", existing.getPassword());
        assertEquals("OPERADOR", existing.getRole());
        assertEquals("INACTIVO", existing.getStatus());

        verify(userRepository).save(existing);
    }

    @Test
    void update_debePermitirMismoRutYMismoCorreoDelUsuarioActual() {
        UserRequestDto request = crearRequest(null);
        User existing = crearUsuario(1L, "ACTIVO");
        User saved = crearUsuario(1L, "ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByRut("11111111-1")).thenReturn(Optional.of(existing));
        when(userRepository.findByEmail("sebastian@test.cl")).thenReturn(Optional.of(existing));
        when(passwordEncoder.encode("123456")).thenReturn("password-encriptada");
        when(userRepository.save(existing)).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        UserResponseDto resultado = userServiceImpl.update(1L, request);

        assertEquals("ACTIVO", resultado.getStatus());
        assertEquals("ACTIVO", existing.getStatus());

        verify(userRepository).save(existing);
    }

    @Test
    void update_debeLanzarBadRequestCuandoRutEsDeOtroUsuario() {
        UserRequestDto request = crearRequest("ACTIVO");
        User existing = crearUsuario(1L, "ACTIVO");
        User other = crearUsuario(2L, "ACTIVO");

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByRut("11111111-1")).thenReturn(Optional.of(other));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userServiceImpl.update(1L, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("Ya existe otro usuario con ese RUT", ex.getReason());

        verify(userRepository, never()).save(any());
    }

    @Test
    void update_debeLanzarBadRequestCuandoCorreoEsDeOtroUsuario() {
        UserRequestDto request = crearRequest("ACTIVO");
        User existing = crearUsuario(1L, "ACTIVO");
        User other = crearUsuario(2L, "ACTIVO");

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByRut("11111111-1")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("sebastian@test.cl")).thenReturn(Optional.of(other));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userServiceImpl.update(1L, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("Ya existe otro usuario con ese correo", ex.getReason());

        verify(userRepository, never()).save(any());
    }

    @Test
    void update_debeLanzarNotFoundCuandoUsuarioNoExiste() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userServiceImpl.update(99L, crearRequest("ACTIVO")));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Usuario no encontrado", ex.getReason());

        verify(userRepository, never()).save(any());
    }

    @Test
    void delete_debeEliminarCuandoExiste() {
        when(userRepository.existsById(1L)).thenReturn(true);

        userServiceImpl.delete(1L);

        verify(userRepository).existsById(1L);
        verify(userRepository).deleteById(1L);
    }

    @Test
    void delete_debeLanzarNotFoundCuandoNoExiste() {
        when(userRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userServiceImpl.delete(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Usuario no encontrado", ex.getReason());

        verify(userRepository, never()).deleteById(any());
    }

    @Test
    void controller_debeCubrirTodosLosEndpoints() {
        UserRequestDto request = crearRequest("ACTIVO");
        UserResponseDto response = crearResponse(1L, "ACTIVO");

        when(userService.findAll()).thenReturn(List.of(response));
        when(userService.findById(1L)).thenReturn(response);
        when(userService.findByRut("11111111-1")).thenReturn(response);
        when(userService.findByRole("ADMIN")).thenReturn(List.of(response));
        when(userService.create(request)).thenReturn(response);
        when(userService.update(1L, request)).thenReturn(response);

        ResponseEntity<List<UserResponseDto>> all = userController.findAll();
        ResponseEntity<UserResponseDto> byId = userController.findById(1L);
        ResponseEntity<UserResponseDto> byRut = userController.findByRut("11111111-1");
        ResponseEntity<List<UserResponseDto>> byRole = userController.findByRole("ADMIN");
        ResponseEntity<UserResponseDto> created = userController.create(request);
        ResponseEntity<UserResponseDto> updated = userController.update(1L, request);
        ResponseEntity<Void> deleted = userController.delete(1L);

        assertEquals(HttpStatus.OK, all.getStatusCode());
        assertEquals(HttpStatus.OK, byId.getStatusCode());
        assertEquals(HttpStatus.OK, byRut.getStatusCode());
        assertEquals(HttpStatus.OK, byRole.getStatusCode());
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, deleted.getStatusCode());

        assertEquals(1L, byId.getBody().getId());
        assertEquals("11111111-1", byRut.getBody().getRut());
        assertEquals(1, byRole.getBody().size());

        verify(userService).delete(1L);
    }

    @Test
    void mapper_toEntity_debeMapearRequestAEntidad() {
        UserMapper realMapper = new UserMapper();
        UserRequestDto request = crearRequest("ACTIVO");

        User entity = realMapper.toEntity(request);

        assertEquals("11111111-1", entity.getRut());
        assertEquals("Sebastian", entity.getName());
        assertEquals("Monsalve", entity.getLastName());
        assertEquals("sebastian@test.cl", entity.getEmail());
        assertEquals("123456", entity.getPassword());
        assertEquals("admin", entity.getRole());
        assertEquals("ACTIVO", entity.getStatus());
    }

    @Test
    void mapper_toDto_debeMapearEntidadAResponse() {
        UserMapper realMapper = new UserMapper();
        User entity = crearUsuario(1L, "ACTIVO");

        UserResponseDto response = realMapper.toDto(entity);

        assertEquals(1L, response.getId());
        assertEquals("11111111-1", response.getRut());
        assertEquals("Sebastian", response.getName());
        assertEquals("Monsalve", response.getLastName());
        assertEquals("sebastian@test.cl", response.getEmail());
        assertEquals("ADMIN", response.getRole());
        assertEquals("ACTIVO", response.getStatus());
        assertNotNull(response.getCreatedAt());
    }

    @Test
    void handler_debeManejarResponseStatusException() {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontrado");

        ResponseEntity<ErrorResponseDto> resultado = handler.handleResponseStatusException(ex);

        assertEquals(HttpStatus.NOT_FOUND, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(404, resultado.getBody().getStatus());
        assertEquals("No encontrado", resultado.getBody().getError());
        assertNotNull(resultado.getBody().getTimestamp());
    }

    @Test
    void handler_debeManejarResponseStatusExceptionSinReason() {
        ApiExceptionHandler handler = new ApiExceptionHandler();

        ResponseEntity<ErrorResponseDto> resultado = handler.handleResponseStatusException(
                new ResponseStatusException(HttpStatus.BAD_REQUEST));

        assertEquals(HttpStatus.BAD_REQUEST, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals("Error en la petición", resultado.getBody().getError());
    }

    @Test
    void handler_debeManejarValidationException() throws NoSuchMethodException {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        UserRequestDto target = new UserRequestDto();

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(target, "userRequestDto");

        bindingResult.addError(new FieldError(
                "userRequestDto",
                "email",
                "El correo debe tener un formato válido"
        ));

        Method method = UserController.class.getDeclaredMethod("create", UserRequestDto.class);
        MethodParameter methodParameter = new MethodParameter(method, 0);

        MethodArgumentNotValidException ex =
                new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponseDto> resultado = handler.handleValidationException(ex);

        assertEquals(HttpStatus.BAD_REQUEST, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(400, resultado.getBody().getStatus());
        assertEquals("Error de validación en los datos ingresados", resultado.getBody().getError());
        assertEquals("El correo debe tener un formato válido", resultado.getBody().getDetails().get("email"));
    }

    @Test
    void handler_debeManejarExceptionGenerica() {
        ApiExceptionHandler handler = new ApiExceptionHandler();

        ResponseEntity<ErrorResponseDto> resultado =
                handler.handleGenericException(new RuntimeException("error"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(500, resultado.getBody().getStatus());
        assertEquals("Error interno del servidor fronterizo. Contacte al administrador.",
                resultado.getBody().getError());
    }

    @Test
    void openApiConfig_debeCrearConfiguracionConBearerAuth() {
        OpenApiConfig config = new OpenApiConfig();

        OpenAPI openAPI = config.customOpenAPI();

        assertNotNull(openAPI);
        assertTrue(openAPI.getServers().get(0).getUrl().contains("localhost:9090"));
        assertEquals("API Gateway (S.D.G.F.)", openAPI.getServers().get(0).getDescription());
        assertTrue(openAPI.getComponents().getSecuritySchemes().containsKey("bearerAuth"));
        assertEquals("bearer", openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getScheme());
        assertEquals("JWT", openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getBearerFormat());
    }

    @Test
    void securityConfig_debeCrearPasswordEncoderYCubrirClase() {
        SecurityConfig config = new SecurityConfig();

        PasswordEncoder encoder = config.passwordEncoder();

        assertNotNull(config);
        assertNotNull(encoder);
        assertTrue(encoder.matches("123456", encoder.encode("123456")));
    }

    @Test
    void entity_prePersist_debeAsignarValoresPorDefecto() {
        User user = new User();

        user.prePersist();

        assertNotNull(user.getCreatedAt());
        assertEquals("ACTIVO", user.getStatus());
    }

    @Test
    void entity_prePersist_noDebeSobrescribirValoresExistentes() {
        User user = crearUsuario(1L, "INACTIVO");
        LocalDateTime fecha = LocalDateTime.of(2026, 1, 1, 10, 0);
        user.setCreatedAt(fecha);

        user.prePersist();

        assertEquals(fecha, user.getCreatedAt());
        assertEquals("INACTIVO", user.getStatus());
    }

    @Test
    void entity_prePersist_debeCorregirEstadoEnBlanco() {
        User user = crearUsuario(1L, "   ");

        user.prePersist();

        assertEquals("ACTIVO", user.getStatus());
    }

    @Test
    void entity_constructorAllArgs_debeGuardarTodosLosCampos() {
        LocalDateTime fecha = LocalDateTime.now();

        User user = new User(
                1L,
                "22222222-2",
                "Ana",
                "Perez",
                "ana@test.cl",
                "clave",
                "USER",
                "ACTIVO",
                fecha
        );

        assertEquals(1L, user.getId());
        assertEquals("22222222-2", user.getRut());
        assertEquals("Ana", user.getName());
        assertEquals("Perez", user.getLastName());
        assertEquals("ana@test.cl", user.getEmail());
        assertEquals("clave", user.getPassword());
        assertEquals("USER", user.getRole());
        assertEquals("ACTIVO", user.getStatus());
        assertEquals(fecha, user.getCreatedAt());
    }

    @Test
    void requestDto_debeCubrirGettersSettersYValidaciones() {
        UserRequestDto request = new UserRequestDto();

        request.setRut("11111111-1");
        request.setName("Sebastian");
        request.setLastName("Monsalve");
        request.setEmail("sebastian@test.cl");
        request.setPassword("123456");
        request.setRole("ADMIN");
        request.setStatus("ACTIVO");

        assertEquals("11111111-1", request.getRut());
        assertEquals("Sebastian", request.getName());
        assertEquals("Monsalve", request.getLastName());
        assertEquals("sebastian@test.cl", request.getEmail());
        assertEquals("123456", request.getPassword());
        assertEquals("ADMIN", request.getRole());
        assertEquals("ACTIVO", request.getStatus());
    }

    @Test
    void requestDto_vacioDebeDetectarErroresDeValidacion() {
        UserRequestDto request = new UserRequestDto();

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<UserRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("rut")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("name")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("lastName")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("email")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("password")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("role")));

        factory.close();
    }

    @Test
    void requestDto_validoNoDebeTenerErroresDeValidacion() {
        UserRequestDto request = crearRequest("ACTIVO");

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<UserRequestDto>> errores = validator.validate(request);

        assertTrue(errores.isEmpty());

        factory.close();
    }

    @Test
    void requestDto_emailInvalidoYPasswordCortaDebenDetectarErrores() {
        UserRequestDto request = crearRequest("ACTIVO");
        request.setEmail("correo-invalido");
        request.setPassword("123");

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<UserRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("email")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("password")));

        factory.close();
    }

    @Test
    void responseDto_debeCubrirConstructorVacioYSetters() {
        UserResponseDto response = new UserResponseDto();
        LocalDateTime fecha = LocalDateTime.now();

        response.setId(10L);
        response.setRut("33333333-3");
        response.setName("Carlos");
        response.setLastName("Rojas");
        response.setEmail("carlos@test.cl");
        response.setRole("OPERADOR");
        response.setStatus("INACTIVO");
        response.setCreatedAt(fecha);

        assertEquals(10L, response.getId());
        assertEquals("33333333-3", response.getRut());
        assertEquals("Carlos", response.getName());
        assertEquals("Rojas", response.getLastName());
        assertEquals("carlos@test.cl", response.getEmail());
        assertEquals("OPERADOR", response.getRole());
        assertEquals("INACTIVO", response.getStatus());
        assertEquals(fecha, response.getCreatedAt());
    }

    @Test
    void responseDto_constructorAllArgs_debeGuardarTodosLosCampos() {
        LocalDateTime fecha = LocalDateTime.now();

        UserResponseDto response = new UserResponseDto(
                1L,
                "44444444-4",
                "Maria",
                "Lopez",
                "maria@test.cl",
                "USER",
                "ACTIVO",
                fecha
        );

        assertEquals(1L, response.getId());
        assertEquals("44444444-4", response.getRut());
        assertEquals("Maria", response.getName());
        assertEquals("Lopez", response.getLastName());
        assertEquals("maria@test.cl", response.getEmail());
        assertEquals("USER", response.getRole());
        assertEquals("ACTIVO", response.getStatus());
        assertEquals(fecha, response.getCreatedAt());
    }

    @Test
    void errorResponseDto_debeCubrirBuilderYSetters() {
        LocalDateTime fecha = LocalDateTime.now();

        ErrorResponseDto error = ErrorResponseDto.builder()
                .timestamp(fecha)
                .status(400)
                .error("Error inicial")
                .details(Map.of("campo", "mensaje"))
                .build();

        error.setTimestamp(fecha.plusMinutes(1));
        error.setStatus(500);
        error.setError("Error actualizado");
        error.setDetails(Map.of("otroCampo", "otro mensaje"));

        assertNotNull(error.getTimestamp());
        assertEquals(500, error.getStatus());
        assertEquals("Error actualizado", error.getError());
        assertEquals("otro mensaje", error.getDetails().get("otroCampo"));
    }

    @Test
    void main_debeInvocarSpringApplicationRunSinLevantarContextoReal() {
        String[] args = new String[]{"--spring.profiles.active=test"};

        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            MsUsersApplication.main(args);

            springApplication.verify(() -> SpringApplication.run(MsUsersApplication.class, args));
        }
    }

    @Test
    void application_debePoderInstanciarse() {
        MsUsersApplication application = new MsUsersApplication();

        assertNotNull(application);
    }

    private UserRequestDto crearRequest(String status) {
        UserRequestDto request = new UserRequestDto();
        request.setRut("11111111-1");
        request.setName("Sebastian");
        request.setLastName("Monsalve");
        request.setEmail("sebastian@test.cl");
        request.setPassword("123456");
        request.setRole("admin");
        request.setStatus(status);
        return request;
    }

    private User crearUsuario(Long id, String status) {
        User user = new User();
        user.setId(id);
        user.setRut("11111111-1");
        user.setName("Sebastian");
        user.setLastName("Monsalve");
        user.setEmail("sebastian@test.cl");
        user.setPassword("clave-original");
        user.setRole("ADMIN");
        user.setStatus(status);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    private UserResponseDto crearResponse(Long id, String status) {
        return new UserResponseDto(
                id,
                "11111111-1",
                "Sebastian",
                "Monsalve",
                "sebastian@test.cl",
                "ADMIN",
                status,
                LocalDateTime.now()
        );
    }
}