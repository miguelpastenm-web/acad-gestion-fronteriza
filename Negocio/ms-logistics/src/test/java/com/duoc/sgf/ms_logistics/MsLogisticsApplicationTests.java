package com.duoc.sgf.ms_logistics;

import com.duoc.sgf.ms_logistics.config.OpenApiConfig;
import com.duoc.sgf.ms_logistics.config.SecurityConfig;
import com.duoc.sgf.ms_logistics.controller.LogisticsController;
import com.duoc.sgf.ms_logistics.controller.handler.ApiExceptionHandler;
import com.duoc.sgf.ms_logistics.model.PuestoFronterizo;
import com.duoc.sgf.ms_logistics.model.dto.ErrorResponseDto;
import com.duoc.sgf.ms_logistics.model.dto.PuestoRequestDto;
import com.duoc.sgf.ms_logistics.model.dto.PuestoResponseDto;
import com.duoc.sgf.ms_logistics.model.mapper.PuestoMapper;
import com.duoc.sgf.ms_logistics.repository.LogisticsRepository;
import com.duoc.sgf.ms_logistics.service.LogisticsService;
import com.duoc.sgf.ms_logistics.service.impl.LogisticsServiceImpl;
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
class LogisticsCoverageTest {

    @Mock
    private LogisticsRepository repository;

    @Mock
    private PuestoMapper mapper;

    @Mock
    private LogisticsService service;

    @InjectMocks
    private LogisticsServiceImpl logisticsServiceImpl;

    @InjectMocks
    private LogisticsController logisticsController;

    @Test
    void crearPuesto_debeCrearPuestoCorrectamente() {
        PuestoRequestDto request = crearRequest();
        PuestoFronterizo entity = crearEntidad(1L);
        PuestoFronterizo saved = crearEntidad(1L);
        PuestoResponseDto response = crearResponse(1L);

        when(mapper.toEntity(request)).thenReturn(entity);
        when(repository.save(entity)).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        PuestoResponseDto resultado = logisticsServiceImpl.crearPuesto(request);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("Paso Los Libertadores", resultado.getName());
        assertEquals("OPERATIVO", resultado.getEstadoOperativo());

        verify(mapper).toEntity(request);
        verify(repository).save(entity);
        verify(mapper).toDto(saved);
    }

    @Test
    void crearPuesto_debeGuardarEntidadMapeada() {
        PuestoRequestDto request = crearRequest();
        PuestoFronterizo entity = crearEntidad(null);
        PuestoFronterizo saved = crearEntidad(10L);
        PuestoResponseDto response = crearResponse(10L);

        when(mapper.toEntity(request)).thenReturn(entity);
        when(repository.save(any(PuestoFronterizo.class))).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        PuestoResponseDto resultado = logisticsServiceImpl.crearPuesto(request);

        assertEquals(10L, resultado.getId());

        ArgumentCaptor<PuestoFronterizo> captor = ArgumentCaptor.forClass(PuestoFronterizo.class);
        verify(repository).save(captor.capture());

        assertEquals("Paso Los Libertadores", captor.getValue().getName());
        assertEquals("Ruta Internacional 60", captor.getValue().getDireccion());
        assertEquals(100, captor.getValue().getCantPersonMax());
        assertEquals(10, captor.getValue().getGuardPerson());
        assertEquals("OPERATIVO", captor.getValue().getEstadoOperativo());
    }

    @Test
    void listarTodo_debeRetornarListaDePuestos() {
        PuestoFronterizo entity = crearEntidad(1L);
        PuestoResponseDto response = crearResponse(1L);

        when(repository.findAll()).thenReturn(List.of(entity));
        when(mapper.toDto(entity)).thenReturn(response);

        List<PuestoResponseDto> resultado = logisticsServiceImpl.listarTodo();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getId());
        assertEquals("Paso Los Libertadores", resultado.get(0).getName());

        verify(repository).findAll();
        verify(mapper).toDto(entity);
    }

    @Test
    void listarTodo_debeRetornarListaVaciaCuandoNoHayPuestos() {
        when(repository.findAll()).thenReturn(List.of());

        List<PuestoResponseDto> resultado = logisticsServiceImpl.listarTodo();

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());

        verify(repository).findAll();
        verify(mapper, never()).toDto(any());
    }

    @Test
    void buscarporId_debeRetornarPuestoCuandoExiste() {
        PuestoFronterizo entity = crearEntidad(1L);
        PuestoResponseDto response = crearResponse(1L);

        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(mapper.toDto(entity)).thenReturn(response);

        PuestoResponseDto resultado = logisticsServiceImpl.buscarporId(1L);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("OPERATIVO", resultado.getEstadoOperativo());

        verify(repository).findById(1L);
        verify(mapper).toDto(entity);
    }

    @Test
    void buscarporId_debeLanzarNotFoundCuandoNoExiste() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> logisticsServiceImpl.buscarporId(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Puesto fronterizo no encontrado", ex.getReason());

        verify(repository).findById(99L);
        verify(mapper, never()).toDto(any());
    }

    @Test
    void actualizarPuesto_debeActualizarCorrectamente() {
        PuestoRequestDto request = crearRequest();
        request.setName("Paso Actualizado");
        request.setDireccion("Nueva dirección");
        request.setCantPersonMax(200);
        request.setGuardPerson(25);
        request.setEstadoOperativo("EN_MANTENCION");

        PuestoFronterizo existing = crearEntidad(1L);
        PuestoFronterizo saved = crearEntidad(1L);
        saved.setName("Paso Actualizado");
        saved.setDireccion("Nueva dirección");
        saved.setCantPersonMax(200);
        saved.setGuardPerson(25);
        saved.setEstadoOperativo("EN_MANTENCION");

        PuestoResponseDto response = crearResponse(1L);
        response.setName("Paso Actualizado");
        response.setDireccion("Nueva dirección");
        response.setCantPersonMax(200);
        response.setGuardPerson(25);
        response.setEstadoOperativo("EN_MANTENCION");

        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        PuestoResponseDto resultado = logisticsServiceImpl.actualizarPuesto(1L, request);

        assertEquals("Paso Actualizado", resultado.getName());
        assertEquals("Nueva dirección", resultado.getDireccion());
        assertEquals(200, resultado.getCantPersonMax());
        assertEquals(25, resultado.getGuardPerson());
        assertEquals("EN_MANTENCION", resultado.getEstadoOperativo());

        assertEquals("Paso Actualizado", existing.getName());
        assertEquals("Nueva dirección", existing.getDireccion());
        assertEquals(200, existing.getCantPersonMax());
        assertEquals(25, existing.getGuardPerson());
        assertEquals("EN_MANTENCION", existing.getEstadoOperativo());

        verify(repository).findById(1L);
        verify(repository).save(existing);
        verify(mapper).toDto(saved);
    }

    @Test
    void actualizarPuesto_debeLanzarNotFoundCuandoNoExiste() {
        PuestoRequestDto request = crearRequest();

        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> logisticsServiceImpl.actualizarPuesto(99L, request));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Puesto fronterizo no encontrado", ex.getReason());

        verify(repository).findById(99L);
        verify(repository, never()).save(any());
        verify(mapper, never()).toDto(any());
    }

    @Test
    void eliminarPuesto_debeEliminarCuandoExiste() {
        PuestoFronterizo entity = crearEntidad(1L);

        when(repository.findById(1L)).thenReturn(Optional.of(entity));

        logisticsServiceImpl.eliminarPuesto(1L);

        verify(repository).findById(1L);
        verify(repository).delete(entity);
    }

    @Test
    void eliminarPuesto_debeLanzarNotFoundCuandoNoExiste() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> logisticsServiceImpl.eliminarPuesto(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Puesto fronterizo no encontrado", ex.getReason());

        verify(repository).findById(99L);
        verify(repository, never()).delete(any());
    }

    @Test
    void controller_crear_debeRetornarCreated() {
        PuestoRequestDto request = crearRequest();
        PuestoResponseDto response = crearResponse(1L);

        when(service.crearPuesto(request)).thenReturn(response);

        ResponseEntity<PuestoResponseDto> resultado = logisticsController.crear(request);

        assertEquals(HttpStatus.CREATED, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(1L, resultado.getBody().getId());

        verify(service).crearPuesto(request);
    }

    @Test
    void controller_listarTodos_debeRetornarOk() {
        PuestoResponseDto response = crearResponse(1L);

        when(service.listarTodo()).thenReturn(List.of(response));

        ResponseEntity<List<PuestoResponseDto>> resultado = logisticsController.listarTodos();

        assertEquals(HttpStatus.OK, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(1, resultado.getBody().size());

        verify(service).listarTodo();
    }

    @Test
    void controller_buscarPorId_debeRetornarOk() {
        PuestoResponseDto response = crearResponse(1L);

        when(service.buscarporId(1L)).thenReturn(response);

        ResponseEntity<PuestoResponseDto> resultado = logisticsController.buscarPorId(1L);

        assertEquals(HttpStatus.OK, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(1L, resultado.getBody().getId());

        verify(service).buscarporId(1L);
    }

    @Test
    void controller_actualizar_debeRetornarOk() {
        PuestoRequestDto request = crearRequest();
        PuestoResponseDto response = crearResponse(1L);

        when(service.actualizarPuesto(1L, request)).thenReturn(response);

        ResponseEntity<PuestoResponseDto> resultado = logisticsController.actualizar(1L, request);

        assertEquals(HttpStatus.OK, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals("Paso Los Libertadores", resultado.getBody().getName());

        verify(service).actualizarPuesto(1L, request);
    }

    @Test
    void controller_eliminar_debeRetornarNoContent() {
        doNothing().when(service).eliminarPuesto(1L);

        ResponseEntity<Void> resultado = logisticsController.eliminar(1L);

        assertEquals(HttpStatus.NO_CONTENT, resultado.getStatusCode());
        assertNull(resultado.getBody());

        verify(service).eliminarPuesto(1L);
    }

    @Test
    void mapper_toEntity_debeMapearRequestAEntidad() {
        PuestoMapper realMapper = new PuestoMapper();
        PuestoRequestDto request = crearRequest();

        PuestoFronterizo entity = realMapper.toEntity(request);

        assertNotNull(entity);
        assertEquals("Paso Los Libertadores", entity.getName());
        assertEquals("Ruta Internacional 60", entity.getDireccion());
        assertEquals(100, entity.getCantPersonMax());
        assertEquals(10, entity.getGuardPerson());
        assertEquals("OPERATIVO", entity.getEstadoOperativo());
    }

    @Test
    void mapper_toDto_debeMapearEntidadAResponse() {
        PuestoMapper realMapper = new PuestoMapper();
        PuestoFronterizo entity = crearEntidad(1L);

        PuestoResponseDto response = realMapper.toDto(entity);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Paso Los Libertadores", response.getName());
        assertEquals("Ruta Internacional 60", response.getDireccion());
        assertEquals(100, response.getCantPersonMax());
        assertEquals(10, response.getGuardPerson());
        assertEquals("OPERATIVO", response.getEstadoOperativo());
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
        PuestoRequestDto target = new PuestoRequestDto();

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(target, "puestoRequestDto");

        bindingResult.addError(new FieldError(
                "puestoRequestDto",
                "name",
                "El nombre del puesto fronterizo es obligatorio"
        ));

        Method method = LogisticsController.class
                .getDeclaredMethod("crear", PuestoRequestDto.class);

        MethodParameter methodParameter = new MethodParameter(method, 0);

        MethodArgumentNotValidException ex =
                new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponseDto> resultado = handler.handleValidationException(ex);

        assertEquals(HttpStatus.BAD_REQUEST, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(400, resultado.getBody().getStatus());
        assertEquals("Error de validación en los datos ingresados", resultado.getBody().getError());
        assertEquals("El nombre del puesto fronterizo es obligatorio",
                resultado.getBody().getDetails().get("name"));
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
        assertEquals("http://localhost:9090", openAPI.getServers().get(0).getUrl());
        assertEquals("API Gateway (S.D.G.F.)", openAPI.getServers().get(0).getDescription());
        assertTrue(openAPI.getComponents().getSecuritySchemes().containsKey("bearerAuth"));
        assertEquals("bearer",
                openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getScheme());
        assertEquals("JWT",
                openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getBearerFormat());
    }

    @Test
    void securityConfig_debePoderInstanciarseParaCubrirClase() {
        SecurityConfig config = new SecurityConfig();

        assertNotNull(config);
    }

    @Test
    void entity_debeCubrirBuilderGettersYSetters() {
        PuestoFronterizo entity = PuestoFronterizo.builder()
                .id(1L)
                .name("Paso Los Libertadores")
                .direccion("Ruta Internacional 60")
                .estadoOperativo("OPERATIVO")
                .cantPersonMax(100)
                .guardPerson(10)
                .build();

        assertEquals(1L, entity.getId());
        assertEquals("Paso Los Libertadores", entity.getName());
        assertEquals("Ruta Internacional 60", entity.getDireccion());
        assertEquals("OPERATIVO", entity.getEstadoOperativo());
        assertEquals(100, entity.getCantPersonMax());
        assertEquals(10, entity.getGuardPerson());
    }

    @Test
    void entity_constructorAllArgs_debeGuardarTodosLosCampos() {
        PuestoFronterizo entity = new PuestoFronterizo(
                1L,
                "Paso Cardenal Samoré",
                "Ruta 215",
                "OPERATIVO",
                300,
                35
        );

        assertEquals(1L, entity.getId());
        assertEquals("Paso Cardenal Samoré", entity.getName());
        assertEquals("Ruta 215", entity.getDireccion());
        assertEquals("OPERATIVO", entity.getEstadoOperativo());
        assertEquals(300, entity.getCantPersonMax());
        assertEquals(35, entity.getGuardPerson());
    }

    @Test
    void requestDto_debeCubrirConstructorVacioYSetters() {
        PuestoRequestDto request = new PuestoRequestDto();

        request.setName("Paso Jama");
        request.setDireccion("Ruta Norte");
        request.setCantPersonMax(500);
        request.setGuardPerson(50);
        request.setEstadoOperativo("OPERATIVO");

        assertEquals("Paso Jama", request.getName());
        assertEquals("Ruta Norte", request.getDireccion());
        assertEquals(500, request.getCantPersonMax());
        assertEquals(50, request.getGuardPerson());
        assertEquals("OPERATIVO", request.getEstadoOperativo());
    }

    @Test
    void requestDto_constructorAllArgs_debeGuardarTodosLosCampos() {
        PuestoRequestDto request = new PuestoRequestDto(
                "Paso Pehuenche",
                "Ruta 115",
                250,
                20,
                "OPERATIVO"
        );

        assertEquals("Paso Pehuenche", request.getName());
        assertEquals("Ruta 115", request.getDireccion());
        assertEquals(250, request.getCantPersonMax());
        assertEquals(20, request.getGuardPerson());
        assertEquals("OPERATIVO", request.getEstadoOperativo());
    }

    @Test
    void requestDto_vacioDebeDetectarErroresDeValidacion() {
        PuestoRequestDto request = new PuestoRequestDto();

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<PuestoRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("name")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("direccion")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("cantPersonMax")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("guardPerson")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("estadoOperativo")));

        factory.close();
    }

    @Test
    void requestDto_validoNoDebeTenerErroresDeValidacion() {
        PuestoRequestDto request = crearRequest();

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<PuestoRequestDto>> errores = validator.validate(request);

        assertTrue(errores.isEmpty());

        factory.close();
    }

    @Test
    void requestDto_conNumerosNegativosDebeDetectarErrores() {
        PuestoRequestDto request = crearRequest();
        request.setCantPersonMax(-1);
        request.setGuardPerson(0);

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<PuestoRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("cantPersonMax")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("guardPerson")));

        factory.close();
    }

    @Test
    void responseDto_debeCubrirBuilderConstructorVacioYSetters() {
        PuestoResponseDto response = new PuestoResponseDto();

        response.setId(1L);
        response.setName("Paso Los Libertadores");
        response.setDireccion("Ruta Internacional 60");
        response.setEstadoOperativo("OPERATIVO");
        response.setCantPersonMax(100);
        response.setGuardPerson(10);

        PuestoResponseDto responseBuilder = PuestoResponseDto.builder()
                .id(2L)
                .name("Paso Integración Austral")
                .direccion("Ruta Austral")
                .estadoOperativo("CERRADO")
                .cantPersonMax(50)
                .guardPerson(5)
                .build();

        assertEquals(1L, response.getId());
        assertEquals("Paso Los Libertadores", response.getName());
        assertEquals("Ruta Internacional 60", response.getDireccion());
        assertEquals("OPERATIVO", response.getEstadoOperativo());
        assertEquals(100, response.getCantPersonMax());
        assertEquals(10, response.getGuardPerson());

        assertEquals(2L, responseBuilder.getId());
        assertEquals("Paso Integración Austral", responseBuilder.getName());
        assertEquals("CERRADO", responseBuilder.getEstadoOperativo());
    }

    @Test
    void responseDto_constructorAllArgs_debeGuardarTodosLosCampos() {
        PuestoResponseDto response = new PuestoResponseDto(
                1L,
                "Paso Futaleufú",
                "Ruta Sur",
                "OPERATIVO",
                120,
                12
        );

        assertEquals(1L, response.getId());
        assertEquals("Paso Futaleufú", response.getName());
        assertEquals("Ruta Sur", response.getDireccion());
        assertEquals("OPERATIVO", response.getEstadoOperativo());
        assertEquals(120, response.getCantPersonMax());
        assertEquals(12, response.getGuardPerson());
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
            MsLogisticsApplication.main(args);

            springApplication.verify(() -> SpringApplication.run(MsLogisticsApplication.class, args));
        }
    }

    @Test
    void application_debePoderInstanciarse() {
        MsLogisticsApplication application = new MsLogisticsApplication();

        assertNotNull(application);
    }

    private PuestoRequestDto crearRequest() {
        PuestoRequestDto request = new PuestoRequestDto();
        request.setName("Paso Los Libertadores");
        request.setDireccion("Ruta Internacional 60");
        request.setCantPersonMax(100);
        request.setGuardPerson(10);
        request.setEstadoOperativo("OPERATIVO");
        return request;
    }

    private PuestoFronterizo crearEntidad(Long id) {
        PuestoFronterizo puesto = new PuestoFronterizo();
        puesto.setId(id);
        puesto.setName("Paso Los Libertadores");
        puesto.setDireccion("Ruta Internacional 60");
        puesto.setCantPersonMax(100);
        puesto.setGuardPerson(10);
        puesto.setEstadoOperativo("OPERATIVO");
        return puesto;
    }

    private PuestoResponseDto crearResponse(Long id) {
        PuestoResponseDto response = new PuestoResponseDto();
        response.setId(id);
        response.setName("Paso Los Libertadores");
        response.setDireccion("Ruta Internacional 60");
        response.setCantPersonMax(100);
        response.setGuardPerson(10);
        response.setEstadoOperativo("OPERATIVO");
        return response;
    }
}