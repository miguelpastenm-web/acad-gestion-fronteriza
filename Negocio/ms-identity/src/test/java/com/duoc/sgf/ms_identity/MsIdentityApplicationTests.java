package com.duoc.sgf.ms_identity;

import com.duoc.sgf.ms_identity.client.UserClient;
import com.duoc.sgf.ms_identity.config.OpenApiConfig;
import com.duoc.sgf.ms_identity.config.SecurityConfig;
import com.duoc.sgf.ms_identity.controller.IdentityDocumentController;
import com.duoc.sgf.ms_identity.controller.handler.ApiExceptionHandler;
import com.duoc.sgf.ms_identity.model.IdentityDocument;
import com.duoc.sgf.ms_identity.model.dto.ErrorResponseDto;
import com.duoc.sgf.ms_identity.model.dto.IdentityDocumentRequestDto;
import com.duoc.sgf.ms_identity.model.dto.IdentityDocumentResponseDto;
import com.duoc.sgf.ms_identity.model.dto.UserBasicDto;
import com.duoc.sgf.ms_identity.repository.IdentityDocumentRepository;
import com.duoc.sgf.ms_identity.service.IdentityDocumentService;
import com.duoc.sgf.ms_identity.service.impl.IdentityDocumentServiceImpl;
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
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MsIdentityApplicationTests {

    @Mock
    private IdentityDocumentRepository identityDocumentRepository;

    @Mock
    private UserClient userClient;

    @Mock
    private IdentityDocumentService identityDocumentService;

    @InjectMocks
    private IdentityDocumentServiceImpl identityDocumentServiceImpl;

    @InjectMocks
    private IdentityDocumentController identityDocumentController;

    @Test
    void findAll_debeRetornarListaDeDocumentos() {
        when(identityDocumentRepository.findAll()).thenReturn(List.of(crearEntidad(1L, "VALIDADO")));

        List<IdentityDocumentResponseDto> resultado = identityDocumentServiceImpl.findAll();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getId());
        assertEquals("VALIDADO", resultado.get(0).getStatus());

        verify(identityDocumentRepository).findAll();
    }

    @Test
    void findById_debeRetornarDocumentoCuandoExiste() {
        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(crearEntidad(1L, "VALIDADO")));

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.findById(1L);

        assertEquals(1L, resultado.getId());
        assertEquals("ABC123456", resultado.getDocumentNumber());
        assertEquals("VALIDADO", resultado.getStatus());

        verify(identityDocumentRepository).findById(1L);
    }

    @Test
    void findById_debeLanzarNotFoundCuandoNoExiste() {
        when(identityDocumentRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.findById(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Documento de identidad no encontrado", ex.getReason());

        verify(identityDocumentRepository).findById(99L);
    }

    @Test
    void findByUserId_debeRetornarDocumentosDelUsuario() {
        when(identityDocumentRepository.findByUserId(1L))
                .thenReturn(List.of(crearEntidad(1L, "PENDIENTE"), crearEntidad(2L, "VALIDADO")));

        List<IdentityDocumentResponseDto> resultado = identityDocumentServiceImpl.findByUserId(1L);

        assertEquals(2, resultado.size());
        assertEquals(1L, resultado.get(0).getUserId());

        verify(identityDocumentRepository).findByUserId(1L);
    }

    @Test
    void findByStatus_debeBuscarConEstadoEnMayusculas() {
        when(identityDocumentRepository.findByStatus("VALIDADO"))
                .thenReturn(List.of(crearEntidad(1L, "VALIDADO")));

        List<IdentityDocumentResponseDto> resultado = identityDocumentServiceImpl.findByStatus("validado");

        assertEquals(1, resultado.size());
        assertEquals("VALIDADO", resultado.get(0).getStatus());

        verify(identityDocumentRepository).findByStatus("VALIDADO");
    }

    @Test
    void create_debeCrearDocumentoNormalizandoCampos() {
        IdentityDocumentRequestDto request = crearRequest(false, false, "activo");

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityDocumentRepository.existsByDocumentNumber("ABC123456")).thenReturn(false);
        when(identityDocumentRepository.save(any(IdentityDocument.class)))
                .thenAnswer(invocation -> {
                    IdentityDocument document = invocation.getArgument(0);
                    document.setId(1L);
                    document.setCreatedAt(LocalDateTime.now());
                    return document;
                });

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.create(request);

        assertEquals(1L, resultado.getId());
        assertEquals("PASAPORTE", resultado.getDocumentType());
        assertEquals("CHILE", resultado.getIssuingCountry());
        assertEquals("ACTIVO", resultado.getStatus());

        ArgumentCaptor<IdentityDocument> captor = ArgumentCaptor.forClass(IdentityDocument.class);
        verify(identityDocumentRepository).save(captor.capture());

        assertFalse(captor.getValue().getMinor());
        assertFalse(captor.getValue().getNotarizedAuthorization());
    }

    @Test
    void create_debeUsarValoresPorDefectoCuandoBooleanosYEstadoSonNulos() {
        IdentityDocumentRequestDto request = crearRequest(null, null, null);

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityDocumentRepository.existsByDocumentNumber("ABC123456")).thenReturn(false);
        when(identityDocumentRepository.save(any(IdentityDocument.class)))
                .thenAnswer(invocation -> {
                    IdentityDocument document = invocation.getArgument(0);
                    document.setId(1L);
                    document.setCreatedAt(LocalDateTime.now());
                    return document;
                });

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.create(request);

        assertFalse(resultado.getMinor());
        assertFalse(resultado.getNotarizedAuthorization());
        assertEquals("PENDIENTE", resultado.getStatus());
    }

    @Test
    void create_debeUsarPendienteCuandoEstadoVieneEnBlanco() {
        IdentityDocumentRequestDto request = crearRequest(true, true, "   ");

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityDocumentRepository.existsByDocumentNumber("ABC123456")).thenReturn(false);
        when(identityDocumentRepository.save(any(IdentityDocument.class)))
                .thenAnswer(invocation -> {
                    IdentityDocument document = invocation.getArgument(0);
                    document.setId(1L);
                    document.setCreatedAt(LocalDateTime.now());
                    return document;
                });

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.create(request);

        assertEquals("PENDIENTE", resultado.getStatus());
        assertTrue(resultado.getMinor());
        assertTrue(resultado.getNotarizedAuthorization());
    }

    @Test
    void create_debeLanzarBadRequestCuandoNumeroEstaDuplicado() {
        IdentityDocumentRequestDto request = crearRequest(false, false, null);

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityDocumentRepository.existsByDocumentNumber("ABC123456")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("Ya existe un documento con ese número", ex.getReason());

        verify(identityDocumentRepository, never()).save(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoUsuarioNoExiste() {
        when(userClient.findById(1L)).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.create(crearRequest(false, false, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El usuario no existe", ex.getReason());

        verify(identityDocumentRepository, never()).save(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoUsuarioEstaInactivo() {
        when(userClient.findById(1L)).thenReturn(crearUsuario("INACTIVO"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.create(crearRequest(false, false, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El usuario no está activo", ex.getReason());

        verify(identityDocumentRepository, never()).existsByDocumentNumber(any());
    }

    @Test
    void create_debeControlarFallaDeMsUsers() {
        when(userClient.findById(1L)).thenThrow(new RuntimeException("servicio caido"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.create(crearRequest(false, false, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("MS-Users no está disponible o el usuario no existe", ex.getReason());

        verify(identityDocumentRepository, never()).save(any());
    }

    @Test
    void update_debeActualizarDocumentoCorrectamente() {
        IdentityDocument existing = crearEntidad(1L, "PENDIENTE");
        IdentityDocumentRequestDto request = crearRequest(true, true, "validado");
        request.setDocumentType("cedula");
        request.setIssuingCountry("argentina");

        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityDocumentRepository.findByDocumentNumber("ABC123456")).thenReturn(Optional.empty());
        when(identityDocumentRepository.save(existing)).thenReturn(existing);

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.update(1L, request);

        assertEquals("CEDULA", resultado.getDocumentType());
        assertEquals("ARGENTINA", resultado.getIssuingCountry());
        assertEquals("VALIDADO", resultado.getStatus());
        assertTrue(resultado.getMinor());
        assertTrue(resultado.getNotarizedAuthorization());

        verify(identityDocumentRepository).save(existing);
    }

    @Test
    void update_debePermitirElMismoNumeroDelDocumentoActual() {
        IdentityDocument existing = crearEntidad(1L, "PENDIENTE");
        IdentityDocumentRequestDto request = crearRequest(false, false, null);

        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityDocumentRepository.findByDocumentNumber("ABC123456")).thenReturn(Optional.of(existing));
        when(identityDocumentRepository.save(existing)).thenReturn(existing);

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.update(1L, request);

        assertEquals("PENDIENTE", resultado.getStatus());

        verify(identityDocumentRepository).save(existing);
    }

    @Test
    void update_debeRechazarNumeroUsadoPorOtroDocumento() {
        IdentityDocument existing = crearEntidad(1L, "PENDIENTE");
        IdentityDocument other = crearEntidad(2L, "VALIDADO");
        IdentityDocumentRequestDto request = crearRequest(false, false, null);

        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityDocumentRepository.findByDocumentNumber("ABC123456")).thenReturn(Optional.of(other));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.update(1L, request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("Ya existe otro documento con ese número", ex.getReason());

        verify(identityDocumentRepository, never()).save(any());
    }

    @Test
    void update_debeUsarFalsosCuandoBooleanosSonNulos() {
        IdentityDocument existing = crearEntidad(1L, "VALIDADO");
        IdentityDocumentRequestDto request = crearRequest(null, null, "");

        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityDocumentRepository.findByDocumentNumber("ABC123456")).thenReturn(Optional.empty());
        when(identityDocumentRepository.save(existing)).thenReturn(existing);

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.update(1L, request);

        assertFalse(resultado.getMinor());
        assertFalse(resultado.getNotarizedAuthorization());
        assertEquals("PENDIENTE", resultado.getStatus());
    }

    @Test
    void update_debeLanzarNotFoundCuandoNoExiste() {
        when(identityDocumentRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.update(99L, crearRequest(false, false, null)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verifyNoInteractions(userClient);
    }

    @Test
    void validateDocument_debeValidarDocumentoVigente() {
        IdentityDocument document = crearEntidad(1L, "PENDIENTE");

        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(document));
        when(identityDocumentRepository.save(document)).thenReturn(document);

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.validateDocument(1L);

        assertEquals("VALIDADO", resultado.getStatus());
    }

    @Test
    void validateDocument_debeRechazarDocumentoVencido() {
        IdentityDocument document = crearEntidad(1L, "PENDIENTE");
        document.setExpirationDate(LocalDate.now().minusDays(1));

        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(document));
        when(identityDocumentRepository.save(document)).thenReturn(document);

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.validateDocument(1L);

        assertEquals("RECHAZADO", resultado.getStatus());
    }

    @Test
    void validateDocument_debeRechazarMenorSinAutorizacion() {
        IdentityDocument document = crearEntidad(1L, "PENDIENTE");
        document.setMinor(true);
        document.setNotarizedAuthorization(false);

        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(document));
        when(identityDocumentRepository.save(document)).thenReturn(document);

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.validateDocument(1L);

        assertEquals("RECHAZADO", resultado.getStatus());
    }

    @Test
    void validateDocument_debeValidarMenorConAutorizacion() {
        IdentityDocument document = crearEntidad(1L, "PENDIENTE");
        document.setMinor(true);
        document.setNotarizedAuthorization(true);

        when(identityDocumentRepository.findById(1L)).thenReturn(Optional.of(document));
        when(identityDocumentRepository.save(document)).thenReturn(document);

        IdentityDocumentResponseDto resultado = identityDocumentServiceImpl.validateDocument(1L);

        assertEquals("VALIDADO", resultado.getStatus());
    }

    @Test
    void validateDocument_debeLanzarNotFoundCuandoNoExiste() {
        when(identityDocumentRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.validateDocument(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verify(identityDocumentRepository, never()).save(any());
    }

    @Test
    void delete_debeEliminarCuandoExiste() {
        when(identityDocumentRepository.existsById(1L)).thenReturn(true);

        identityDocumentServiceImpl.delete(1L);

        verify(identityDocumentRepository).deleteById(1L);
    }

    @Test
    void delete_debeLanzarNotFoundCuandoNoExiste() {
        when(identityDocumentRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> identityDocumentServiceImpl.delete(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

        verify(identityDocumentRepository, never()).deleteById(any());
    }

    @Test
    void controller_debeCubrirTodosLosEndpoints() {
        IdentityDocumentRequestDto request = crearRequest(false, false, "PENDIENTE");
        IdentityDocumentResponseDto response = crearResponse(1L, "PENDIENTE");

        when(identityDocumentService.findAll()).thenReturn(List.of(response));
        when(identityDocumentService.findById(1L)).thenReturn(response);
        when(identityDocumentService.findByUserId(1L)).thenReturn(List.of(response));
        when(identityDocumentService.findByStatus("PENDIENTE")).thenReturn(List.of(response));
        when(identityDocumentService.create(request)).thenReturn(response);
        when(identityDocumentService.update(1L, request)).thenReturn(response);
        when(identityDocumentService.validateDocument(1L)).thenReturn(response);

        ResponseEntity<List<IdentityDocumentResponseDto>> all = identityDocumentController.findAll();
        ResponseEntity<IdentityDocumentResponseDto> byId = identityDocumentController.findById(1L);
        ResponseEntity<List<IdentityDocumentResponseDto>> byUser = identityDocumentController.findByUserId(1L);
        ResponseEntity<List<IdentityDocumentResponseDto>> byStatus = identityDocumentController.findByStatus("PENDIENTE");
        ResponseEntity<IdentityDocumentResponseDto> created = identityDocumentController.create(request);
        ResponseEntity<IdentityDocumentResponseDto> updated = identityDocumentController.update(1L, request);
        ResponseEntity<IdentityDocumentResponseDto> validated = identityDocumentController.validateDocument(1L);
        ResponseEntity<Void> deleted = identityDocumentController.delete(1L);

        assertEquals(HttpStatus.OK, all.getStatusCode());
        assertEquals(HttpStatus.OK, byId.getStatusCode());
        assertEquals(HttpStatus.OK, byUser.getStatusCode());
        assertEquals(HttpStatus.OK, byStatus.getStatusCode());
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertEquals(HttpStatus.OK, validated.getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, deleted.getStatusCode());

        verify(identityDocumentService).delete(1L);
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
        IdentityDocumentRequestDto target = new IdentityDocumentRequestDto();

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(target, "identityDocumentRequestDto");

        bindingResult.addError(new FieldError(
                "identityDocumentRequestDto",
                "userId",
                "El id es obligatorio"
        ));

        Method method = IdentityDocumentController.class
                .getDeclaredMethod("create", IdentityDocumentRequestDto.class);

        MethodParameter methodParameter = new MethodParameter(method, 0);

        MethodArgumentNotValidException ex =
                new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponseDto> resultado = handler.handleValidationException(ex);

        assertEquals(HttpStatus.BAD_REQUEST, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(400, resultado.getBody().getStatus());
        assertEquals("Error de validación en los datos ingresados", resultado.getBody().getError());
        assertEquals("El id es obligatorio", resultado.getBody().getDetails().get("userId"));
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
        assertTrue(openAPI.getComponents().getSecuritySchemes().containsKey("bearerAuth"));
        assertEquals("bearer", openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getScheme());
        assertEquals("JWT", openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getBearerFormat());
    }

    @Test
    void securityConfig_debePoderInstanciarseParaCubrirClase() {
        SecurityConfig config = new SecurityConfig();

        assertNotNull(config);
    }

    @Test
    void securityConfig_debeTenerMetodoSecurityFilterChain() throws Exception {
        SecurityConfig config = new SecurityConfig();

        Method method = SecurityConfig.class.getDeclaredMethod(
                "securityFilterChain",
                Class.forName("org.springframework.security.config.annotation.web.builders.HttpSecurity")
        );

        assertNotNull(config);
        assertNotNull(method);
        assertEquals("securityFilterChain", method.getName());
    }

    @Test
    void entity_prePersist_debeAsignarValoresPorDefecto() {
        IdentityDocument document = new IdentityDocument();

        document.prePersist();

        assertNotNull(document.getCreatedAt());
        assertEquals("PENDIENTE", document.getStatus());
        assertFalse(document.getMinor());
        assertFalse(document.getNotarizedAuthorization());
    }

    @Test
    void entity_prePersist_noDebeSobrescribirValoresExistentes() {
        IdentityDocument document = crearEntidad(1L, "VALIDADO");
        LocalDateTime fecha = LocalDateTime.of(2026, 1, 1, 10, 0);

        document.setCreatedAt(fecha);
        document.setMinor(true);
        document.setNotarizedAuthorization(true);

        document.prePersist();

        assertEquals(fecha, document.getCreatedAt());
        assertEquals("VALIDADO", document.getStatus());
        assertTrue(document.getMinor());
        assertTrue(document.getNotarizedAuthorization());
    }

    @Test
    void entity_prePersist_debeCorregirEstadoEnBlanco() {
        IdentityDocument document = crearEntidad(1L, "   ");

        document.prePersist();

        assertEquals("PENDIENTE", document.getStatus());
    }

    @Test
    void entity_constructorAllArgs_debeGuardarTodosLosCampos() {
        LocalDate fechaVencimiento = LocalDate.now().plusYears(2);
        LocalDateTime fechaCreacion = LocalDateTime.now();

        IdentityDocument document = new IdentityDocument(
                1L,
                2L,
                "PASAPORTE",
                "P123",
                "CHILE",
                "Ana",
                "Perez",
                fechaVencimiento,
                false,
                true,
                "VALIDADO",
                fechaCreacion
        );

        assertEquals(1L, document.getId());
        assertEquals(2L, document.getUserId());
        assertEquals("P123", document.getDocumentNumber());
        assertFalse(document.getMinor());
        assertTrue(document.getNotarizedAuthorization());
        assertEquals(fechaCreacion, document.getCreatedAt());
    }

    @Test
    void requestDto_debeCubrirGettersSettersYValidaciones() {
        IdentityDocumentRequestDto request = new IdentityDocumentRequestDto();

        request.setUserId(1L);
        request.setDocumentType("PASAPORTE");
        request.setDocumentNumber("ABC123456");
        request.setIssuingCountry("CHILE");
        request.setHolderName("Ana");
        request.setHolderLastName("Perez");
        request.setExpirationDate(LocalDate.now().plusYears(1));
        request.setMinor(false);
        request.setNotarizedAuthorization(true);
        request.setStatus("PENDIENTE");

        assertEquals(1L, request.getUserId());
        assertEquals("PASAPORTE", request.getDocumentType());
        assertEquals("ABC123456", request.getDocumentNumber());
        assertEquals("CHILE", request.getIssuingCountry());
        assertEquals("Ana", request.getHolderName());
        assertEquals("Perez", request.getHolderLastName());
        assertTrue(request.getExpirationDate().isAfter(LocalDate.now()));
        assertFalse(request.getMinor());
        assertTrue(request.getNotarizedAuthorization());
        assertEquals("PENDIENTE", request.getStatus());
    }

    @Test
    void requestDto_debeDetectarErroresDeValidacion() {
        IdentityDocumentRequestDto request = new IdentityDocumentRequestDto();

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<IdentityDocumentRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("userId")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("documentType")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("documentNumber")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("issuingCountry")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("holderName")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("holderLastName")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("expirationDate")));

        factory.close();
    }

    @Test
    void requestDto_validoNoDebeTenerErroresDeValidacion() {
        IdentityDocumentRequestDto request = crearRequest(false, false, "PENDIENTE");

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<IdentityDocumentRequestDto>> errores = validator.validate(request);

        assertTrue(errores.isEmpty());

        factory.close();
    }

    @Test
    void requestDto_fechaVencimientoPasadaDebeDetectarError() {
        IdentityDocumentRequestDto request = crearRequest(false, false, "PENDIENTE");
        request.setExpirationDate(LocalDate.now().minusDays(1));

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<IdentityDocumentRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("expirationDate")));

        factory.close();
    }

    @Test
    void responseDto_debeCubrirConstructorVacioYTodosLosSetters() {
        IdentityDocumentResponseDto response = new IdentityDocumentResponseDto();
        LocalDate fechaVencimiento = LocalDate.now().plusYears(3);
        LocalDateTime fechaCreacion = LocalDateTime.now();

        response.setId(10L);
        response.setUserId(20L);
        response.setDocumentType("CEDULA");
        response.setDocumentNumber("RUN123456");
        response.setIssuingCountry("CHILE");
        response.setHolderName("Carlos");
        response.setHolderLastName("Rojas");
        response.setExpirationDate(fechaVencimiento);
        response.setMinor(true);
        response.setNotarizedAuthorization(true);
        response.setStatus("VALIDADO");
        response.setCreatedAt(fechaCreacion);

        assertEquals(10L, response.getId());
        assertEquals(20L, response.getUserId());
        assertEquals("CEDULA", response.getDocumentType());
        assertEquals("RUN123456", response.getDocumentNumber());
        assertEquals("CHILE", response.getIssuingCountry());
        assertEquals("Carlos", response.getHolderName());
        assertEquals("Rojas", response.getHolderLastName());
        assertEquals(fechaVencimiento, response.getExpirationDate());
        assertTrue(response.getMinor());
        assertTrue(response.getNotarizedAuthorization());
        assertEquals("VALIDADO", response.getStatus());
        assertEquals(fechaCreacion, response.getCreatedAt());
    }

    @Test
    void responseDto_debeCubrirAllArgsConstructorCompleto() {
        LocalDate expirationDate = LocalDate.now().plusYears(1);
        LocalDateTime createdAt = LocalDateTime.now();

        IdentityDocumentResponseDto response = new IdentityDocumentResponseDto(
                99L,
                88L,
                "PASAPORTE",
                "XYZ987",
                "CHILE",
                "Pedro",
                "Gomez",
                expirationDate,
                true,
                true,
                "VALIDADO",
                createdAt
        );

        assertEquals(99L, response.getId());
        assertEquals(88L, response.getUserId());
        assertEquals("PASAPORTE", response.getDocumentType());
        assertEquals("XYZ987", response.getDocumentNumber());
        assertEquals("CHILE", response.getIssuingCountry());
        assertEquals("Pedro", response.getHolderName());
        assertEquals("Gomez", response.getHolderLastName());
        assertEquals(expirationDate, response.getExpirationDate());
        assertTrue(response.getMinor());
        assertTrue(response.getNotarizedAuthorization());
        assertEquals("VALIDADO", response.getStatus());
        assertEquals(createdAt, response.getCreatedAt());
    }

    @Test
    void userBasicDto_debeCubrirTodosLosGettersYSetters() {
        UserBasicDto user = new UserBasicDto();
        LocalDateTime fecha = LocalDateTime.now();

        user.setId(5L);
        user.setRut("11111111-1");
        user.setName("Sebastian");
        user.setLastName("Monsalve");
        user.setEmail("sebastian@test.cl");
        user.setRole("ADMIN");
        user.setStatus("ACTIVO");
        user.setCreatedAt(fecha);

        assertEquals(5L, user.getId());
        assertEquals("11111111-1", user.getRut());
        assertEquals("Sebastian", user.getName());
        assertEquals("Monsalve", user.getLastName());
        assertEquals("sebastian@test.cl", user.getEmail());
        assertEquals("ADMIN", user.getRole());
        assertEquals("ACTIVO", user.getStatus());
        assertEquals(fecha, user.getCreatedAt());
    }

    @Test
    void errorResponseDto_debeCubrirBuilderYSettersCompletos() {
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

        assertEquals(500, error.getStatus());
        assertEquals("Error actualizado", error.getError());
        assertEquals("otro mensaje", error.getDetails().get("otroCampo"));
        assertNotNull(error.getTimestamp());
    }

    @Test
    void clasesPrincipales_debenInstanciarseParaCoberturaDeClass() throws Exception {
        Object identityDocument = Class.forName("com.duoc.sgf.ms_identity.model.IdentityDocument")
                .getDeclaredConstructor()
                .newInstance();

        Object requestDto = Class.forName("com.duoc.sgf.ms_identity.model.dto.IdentityDocumentRequestDto")
                .getDeclaredConstructor()
                .newInstance();

        Object responseDto = Class.forName("com.duoc.sgf.ms_identity.model.dto.IdentityDocumentResponseDto")
                .getDeclaredConstructor()
                .newInstance();

        Object userDto = Class.forName("com.duoc.sgf.ms_identity.model.dto.UserBasicDto")
                .getDeclaredConstructor()
                .newInstance();

        assertNotNull(identityDocument);
        assertNotNull(requestDto);
        assertNotNull(responseDto);
        assertNotNull(userDto);

        assertInstanceOf(IdentityDocument.class, identityDocument);
        assertInstanceOf(IdentityDocumentRequestDto.class, requestDto);
        assertInstanceOf(IdentityDocumentResponseDto.class, responseDto);
        assertInstanceOf(UserBasicDto.class, userDto);
    }

    @Test
    void dtoResponseUserYError_debenCubrirConstructoresYBuilder() {
        LocalDateTime fecha = LocalDateTime.now();

        IdentityDocumentResponseDto response = crearResponse(1L, "VALIDADO");
        UserBasicDto user = crearUsuario("ACTIVO");
        ErrorResponseDto error = ErrorResponseDto.builder()
                .timestamp(fecha)
                .status(400)
                .error("Error")
                .details(Map.of("campo", "mensaje"))
                .build();

        assertEquals("VALIDADO", response.getStatus());
        assertEquals("Ana", user.getName());
        assertEquals(400, error.getStatus());
        assertEquals("mensaje", error.getDetails().get("campo"));
    }

    @Test
    void main_debeInvocarSpringApplicationRunSinLevantarContextoReal() {
        String[] args = new String[]{"--spring.profiles.active=test"};

        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            MsIdentityApplication.main(args);

            springApplication.verify(() -> SpringApplication.run(MsIdentityApplication.class, args));
        }
    }

    @Test
    void application_debePoderInstanciarse() {
        MsIdentityApplication application = new MsIdentityApplication();

        assertNotNull(application);
    }

    private IdentityDocumentRequestDto crearRequest(Boolean minor, Boolean authorization, String status) {
        IdentityDocumentRequestDto request = new IdentityDocumentRequestDto();
        request.setUserId(1L);
        request.setDocumentType("pasaporte");
        request.setDocumentNumber("ABC123456");
        request.setIssuingCountry("chile");
        request.setHolderName("Ana");
        request.setHolderLastName("Perez");
        request.setExpirationDate(LocalDate.now().plusYears(2));
        request.setMinor(minor);
        request.setNotarizedAuthorization(authorization);
        request.setStatus(status);
        return request;
    }

    private IdentityDocument crearEntidad(Long id, String status) {
        IdentityDocument document = new IdentityDocument();
        document.setId(id);
        document.setUserId(1L);
        document.setDocumentType("PASAPORTE");
        document.setDocumentNumber("ABC123456");
        document.setIssuingCountry("CHILE");
        document.setHolderName("Ana");
        document.setHolderLastName("Perez");
        document.setExpirationDate(LocalDate.now().plusYears(2));
        document.setMinor(false);
        document.setNotarizedAuthorization(false);
        document.setStatus(status);
        document.setCreatedAt(LocalDateTime.now());
        return document;
    }

    private IdentityDocumentResponseDto crearResponse(Long id, String status) {
        return new IdentityDocumentResponseDto(
                id,
                1L,
                "PASAPORTE",
                "ABC123456",
                "CHILE",
                "Ana",
                "Perez",
                LocalDate.now().plusYears(2),
                false,
                false,
                status,
                LocalDateTime.now()
        );
    }

    private UserBasicDto crearUsuario(String status) {
        UserBasicDto user = new UserBasicDto();
        user.setId(1L);
        user.setRut("11111111-1");
        user.setName("Ana");
        user.setLastName("Perez");
        user.setEmail("ana@test.cl");
        user.setRole("USER");
        user.setStatus(status);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }
}