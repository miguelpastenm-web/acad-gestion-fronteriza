package com.duoc.sgf.ms_visa;

import com.duoc.sgf.ms_visa.client.IdentityClient;
import com.duoc.sgf.ms_visa.client.UserClient;
import com.duoc.sgf.ms_visa.config.OpenApiConfig;
import com.duoc.sgf.ms_visa.config.SecurityConfig;
import com.duoc.sgf.ms_visa.controller.VisaRequestController;
import com.duoc.sgf.ms_visa.controller.handler.ApiExceptionHandler;
import com.duoc.sgf.ms_visa.model.VisaRequest;
import com.duoc.sgf.ms_visa.model.dto.ErrorResponseDto;
import com.duoc.sgf.ms_visa.model.dto.IdentityDocumentBasicDto;
import com.duoc.sgf.ms_visa.model.dto.UserBasicDto;
import com.duoc.sgf.ms_visa.model.dto.VisaRequestDto;
import com.duoc.sgf.ms_visa.model.dto.VisaResponseDto;
import com.duoc.sgf.ms_visa.model.mapper.VisaRequestMapper;
import com.duoc.sgf.ms_visa.repository.VisaRequestRepository;
import com.duoc.sgf.ms_visa.service.VisaRequestService;
import com.duoc.sgf.ms_visa.service.impl.VisaRequestServiceImpl;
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
class VisaRequestCoverageTest {

    @Mock
    private VisaRequestRepository visaRequestRepository;

    @Mock
    private VisaRequestMapper mapper;

    @Mock
    private UserClient userClient;

    @Mock
    private IdentityClient identityClient;

    @Mock
    private VisaRequestService visaRequestService;

    @InjectMocks
    private VisaRequestServiceImpl visaRequestServiceImpl;

    @InjectMocks
    private VisaRequestController visaRequestController;

    @Test
    void findAll_debeRetornarListaDeVisas() {
        VisaRequest entity = crearEntidad(1L, "PENDIENTE");
        VisaResponseDto dto = crearResponse(1L, "PENDIENTE");

        when(visaRequestRepository.findAll()).thenReturn(List.of(entity));
        when(mapper.toDto(entity)).thenReturn(dto);

        List<VisaResponseDto> resultado = visaRequestServiceImpl.findAll();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getId());
        assertEquals("PENDIENTE", resultado.get(0).getStatus());

        verify(visaRequestRepository).findAll();
        verify(mapper).toDto(entity);
    }

    @Test
    void findById_debeRetornarVisaCuandoExiste() {
        VisaRequest entity = crearEntidad(1L, "APROBADA");
        VisaResponseDto dto = crearResponse(1L, "APROBADA");

        when(visaRequestRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(mapper.toDto(entity)).thenReturn(dto);

        VisaResponseDto resultado = visaRequestServiceImpl.findById(1L);

        assertEquals(1L, resultado.getId());
        assertEquals("APROBADA", resultado.getStatus());

        verify(visaRequestRepository).findById(1L);
        verify(mapper).toDto(entity);
    }

    @Test
    void findById_debeLanzarNotFoundCuandoNoExiste() {
        when(visaRequestRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.findById(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Solicitud de visa no encontrada", ex.getReason());

        verify(visaRequestRepository).findById(99L);
        verify(mapper, never()).toDto(any());
    }

    @Test
    void findByUserId_debeRetornarVisasDelUsuario() {
        VisaRequest entity = crearEntidad(1L, "PENDIENTE");
        VisaResponseDto dto = crearResponse(1L, "PENDIENTE");

        when(visaRequestRepository.findByUserId(1L)).thenReturn(List.of(entity));
        when(mapper.toDto(entity)).thenReturn(dto);

        List<VisaResponseDto> resultado = visaRequestServiceImpl.findByUserId(1L);

        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getUserId());

        verify(visaRequestRepository).findByUserId(1L);
    }

    @Test
    void findByStatus_debeBuscarEnMayuscula() {
        VisaRequest entity = crearEntidad(1L, "APROBADA");
        VisaResponseDto dto = crearResponse(1L, "APROBADA");

        when(visaRequestRepository.findByStatus("APROBADA")).thenReturn(List.of(entity));
        when(mapper.toDto(entity)).thenReturn(dto);

        List<VisaResponseDto> resultado = visaRequestServiceImpl.findByStatus("aprobada");

        assertEquals(1, resultado.size());
        assertEquals("APROBADA", resultado.get(0).getStatus());

        verify(visaRequestRepository).findByStatus("APROBADA");
    }

    @Test
    void create_debeCrearVisaConDatosValidosYEstadoPendiente() {
        VisaRequestDto request = crearRequest(null);
        VisaRequest entity = crearEntidad(null, null);
        VisaRequest saved = crearEntidad(1L, "PENDIENTE");
        VisaResponseDto response = crearResponse(1L, "PENDIENTE");

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));
        when(mapper.toEntity(request)).thenReturn(entity);
        when(visaRequestRepository.save(any(VisaRequest.class))).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        VisaResponseDto resultado = visaRequestServiceImpl.create(request);

        assertEquals(1L, resultado.getId());
        assertEquals("PENDIENTE", resultado.getStatus());

        ArgumentCaptor<VisaRequest> captor = ArgumentCaptor.forClass(VisaRequest.class);
        verify(visaRequestRepository).save(captor.capture());

        assertEquals("TURISMO", captor.getValue().getVisaType());
        assertEquals("ARGENTINA", captor.getValue().getDestinationCountry());
        assertEquals("PENDIENTE", captor.getValue().getStatus());
    }

    @Test
    void create_debeCrearVisaConEstadoEnMayusculaCuandoVieneInformado() {
        VisaRequestDto request = crearRequest("aprobada");
        VisaRequest entity = crearEntidad(null, null);
        VisaRequest saved = crearEntidad(1L, "APROBADA");
        VisaResponseDto response = crearResponse(1L, "APROBADA");

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDO"));
        when(mapper.toEntity(request)).thenReturn(entity);
        when(visaRequestRepository.save(any(VisaRequest.class))).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        VisaResponseDto resultado = visaRequestServiceImpl.create(request);

        assertEquals("APROBADA", resultado.getStatus());

        ArgumentCaptor<VisaRequest> captor = ArgumentCaptor.forClass(VisaRequest.class);
        verify(visaRequestRepository).save(captor.capture());
        assertEquals("APROBADA", captor.getValue().getStatus());
    }

    @Test
    void create_debeLanzarBadRequestCuandoUsuarioNoExiste() {
        VisaRequestDto request = crearRequest(null);

        when(userClient.findById(1L)).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El usuario no existe", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
        verify(identityClient, never()).findById(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoUsuarioEstaInactivo() {
        VisaRequestDto request = crearRequest(null);

        when(userClient.findById(1L)).thenReturn(crearUsuario("INACTIVO"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El usuario no está activo", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
        verify(identityClient, never()).findById(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoMsUsersFalla() {
        VisaRequestDto request = crearRequest(null);

        when(userClient.findById(1L)).thenThrow(new RuntimeException("ms users caido"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("MS-Users no está disponible o el usuario no existe", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoDocumentoNoExiste() {
        VisaRequestDto request = crearRequest(null);

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El documento de identidad no existe", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoDocumentoNoPerteneceAlUsuario() {
        VisaRequestDto request = crearRequest(null);

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(99L, "VALIDADO"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El documento no pertenece al usuario indicado", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoDocumentoNoEstaValidado() {
        VisaRequestDto request = crearRequest(null);

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "RECHAZADO"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("El documento de identidad no está validado", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoMsIdentityFalla() {
        VisaRequestDto request = crearRequest(null);

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenThrow(new RuntimeException("ms identity caido"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("MS-Identity no está disponible o el documento no existe", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoFechaFinEsIgualAInicio() {
        VisaRequestDto request = crearRequest(null);
        request.setEndDate(request.getStartDate());

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("La fecha de término debe ser posterior a la fecha de inicio", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void create_debeLanzarBadRequestCuandoFechaFinEsAntesDeInicio() {
        VisaRequestDto request = crearRequest(null);
        request.setEndDate(request.getStartDate().minusDays(1));

        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.create(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("La fecha de término debe ser posterior a la fecha de inicio", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void update_debeActualizarVisaCorrectamente() {
        VisaRequestDto request = crearRequest("en_revision");
        request.setVisaType("trabajo");
        request.setDestinationCountry("peru");

        VisaRequest existing = crearEntidad(1L, "PENDIENTE");
        VisaRequest updated = crearEntidad(1L, "EN_REVISION");
        VisaResponseDto response = crearResponse(1L, "EN_REVISION");

        when(visaRequestRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));
        when(visaRequestRepository.save(existing)).thenReturn(updated);
        when(mapper.toDto(updated)).thenReturn(response);

        VisaResponseDto resultado = visaRequestServiceImpl.update(1L, request);

        assertEquals("EN_REVISION", resultado.getStatus());
        assertEquals("TRABAJO", existing.getVisaType());
        assertEquals("PERU", existing.getDestinationCountry());
        assertEquals("EN_REVISION", existing.getStatus());

        verify(visaRequestRepository).save(existing);
    }

    @Test
    void update_debeUsarPendienteCuandoEstadoVieneBlanco() {
        VisaRequestDto request = crearRequest("   ");
        VisaRequest existing = crearEntidad(1L, "APROBADA");
        VisaRequest updated = crearEntidad(1L, "PENDIENTE");
        VisaResponseDto response = crearResponse(1L, "PENDIENTE");

        when(visaRequestRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDO"));
        when(visaRequestRepository.save(existing)).thenReturn(updated);
        when(mapper.toDto(updated)).thenReturn(response);

        VisaResponseDto resultado = visaRequestServiceImpl.update(1L, request);

        assertEquals("PENDIENTE", resultado.getStatus());
        assertEquals("PENDIENTE", existing.getStatus());
    }

    @Test
    void update_debeLanzarNotFoundCuandoNoExiste() {
        when(visaRequestRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.update(99L, crearRequest(null)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Solicitud de visa no encontrada", ex.getReason());

        verifyNoInteractions(userClient);
        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void approve_debeAprobarVisaValida() {
        VisaRequest existing = crearEntidad(1L, "PENDIENTE");
        VisaRequest saved = crearEntidad(1L, "APROBADA");
        VisaResponseDto response = crearResponse(1L, "APROBADA");

        when(visaRequestRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
        when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));
        when(visaRequestRepository.save(existing)).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        VisaResponseDto resultado = visaRequestServiceImpl.approve(1L);

        assertEquals("APROBADA", resultado.getStatus());
        assertEquals("APROBADA", existing.getStatus());
        assertEquals("Solicitud aprobada correctamente", existing.getObservations());
    }

    @Test
    void approve_debeLanzarNotFoundCuandoNoExiste() {
        when(visaRequestRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.approve(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Solicitud de visa no encontrada", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void reject_debeRechazarVisaExistente() {
        VisaRequest existing = crearEntidad(1L, "PENDIENTE");
        VisaRequest saved = crearEntidad(1L, "RECHAZADA");
        VisaResponseDto response = crearResponse(1L, "RECHAZADA");

        when(visaRequestRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(visaRequestRepository.save(existing)).thenReturn(saved);
        when(mapper.toDto(saved)).thenReturn(response);

        VisaResponseDto resultado = visaRequestServiceImpl.reject(1L);

        assertEquals("RECHAZADA", resultado.getStatus());
        assertEquals("RECHAZADA", existing.getStatus());
        assertEquals("Solicitud rechazada por revisión administrativa", existing.getObservations());
    }

    @Test
    void reject_debeLanzarNotFoundCuandoNoExiste() {
        when(visaRequestRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.reject(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Solicitud de visa no encontrada", ex.getReason());

        verify(visaRequestRepository, never()).save(any());
    }

    @Test
    void delete_debeEliminarCuandoExiste() {
        when(visaRequestRepository.existsById(1L)).thenReturn(true);

        visaRequestServiceImpl.delete(1L);

        verify(visaRequestRepository).existsById(1L);
        verify(visaRequestRepository).deleteById(1L);
    }

    @Test
    void delete_debeLanzarNotFoundCuandoNoExiste() {
        when(visaRequestRepository.existsById(99L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> visaRequestServiceImpl.delete(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Solicitud de visa no encontrada", ex.getReason());

        verify(visaRequestRepository, never()).deleteById(any());
    }

    @Test
    void controller_debeCubrirTodosLosEndpoints() {
        VisaRequestDto request = crearRequest("PENDIENTE");
        VisaResponseDto response = crearResponse(1L, "PENDIENTE");

        when(visaRequestService.findAll()).thenReturn(List.of(response));
        when(visaRequestService.findById(1L)).thenReturn(response);
        when(visaRequestService.findByUserId(1L)).thenReturn(List.of(response));
        when(visaRequestService.findByStatus("PENDIENTE")).thenReturn(List.of(response));
        when(visaRequestService.create(request)).thenReturn(response);
        when(visaRequestService.update(1L, request)).thenReturn(response);
        when(visaRequestService.approve(1L)).thenReturn(response);
        when(visaRequestService.reject(1L)).thenReturn(response);

        ResponseEntity<List<VisaResponseDto>> all = visaRequestController.findAll();
        ResponseEntity<VisaResponseDto> byId = visaRequestController.findById(1L);
        ResponseEntity<List<VisaResponseDto>> byUser = visaRequestController.findByUserId(1L);
        ResponseEntity<List<VisaResponseDto>> byStatus = visaRequestController.findByStatus("PENDIENTE");
        ResponseEntity<VisaResponseDto> created = visaRequestController.create(request);
        ResponseEntity<VisaResponseDto> updated = visaRequestController.update(1L, request);
        ResponseEntity<VisaResponseDto> approved = visaRequestController.approve(1L);
        ResponseEntity<VisaResponseDto> rejected = visaRequestController.reject(1L);
        ResponseEntity<Void> deleted = visaRequestController.delete(1L);

        assertEquals(HttpStatus.OK, all.getStatusCode());
        assertEquals(HttpStatus.OK, byId.getStatusCode());
        assertEquals(HttpStatus.OK, byUser.getStatusCode());
        assertEquals(HttpStatus.OK, byStatus.getStatusCode());
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertEquals(HttpStatus.OK, approved.getStatusCode());
        assertEquals(HttpStatus.OK, rejected.getStatusCode());
        assertEquals(HttpStatus.NO_CONTENT, deleted.getStatusCode());
        assertEquals(1L, byId.getBody().getId());

        verify(visaRequestService).delete(1L);
    }

    @Test
    void mapper_toEntity_debeMapearDtoAEntidad() {
        VisaRequestMapper realMapper = new VisaRequestMapper();
        VisaRequestDto request = crearRequest("PENDIENTE");

        VisaRequest entity = realMapper.toEntity(request);

        assertEquals(1L, entity.getUserId());
        assertEquals(2L, entity.getIdentityDocumentId());
        assertEquals("turismo", entity.getVisaType());
        assertEquals("argentina", entity.getDestinationCountry());
        assertEquals("Vacaciones", entity.getTravelPurpose());
        assertEquals("PENDIENTE", entity.getStatus());
        assertEquals("Observación de prueba", entity.getObservations());
    }

    @Test
    void mapper_toDto_debeMapearEntidadAResponse() {
        VisaRequestMapper realMapper = new VisaRequestMapper();
        VisaRequest entity = crearEntidad(1L, "APROBADA");

        VisaResponseDto dto = realMapper.toDto(entity);

        assertEquals(1L, dto.getId());
        assertEquals(1L, dto.getUserId());
        assertEquals(2L, dto.getIdentityDocumentId());
        assertEquals("TURISMO", dto.getVisaType());
        assertEquals("ARGENTINA", dto.getDestinationCountry());
        assertEquals("APROBADA", dto.getStatus());
        assertNotNull(dto.getCreatedAt());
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
        VisaRequestDto target = new VisaRequestDto();

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(target, "visaRequestDto");

        bindingResult.addError(new FieldError(
                "visaRequestDto",
                "userId",
                "El id del usuario es obligatorio"
        ));

        Method method = VisaRequestController.class
                .getDeclaredMethod("create", VisaRequestDto.class);

        MethodParameter methodParameter = new MethodParameter(method, 0);

        MethodArgumentNotValidException ex =
                new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponseDto> resultado = handler.handleValidationException(ex);

        assertEquals(HttpStatus.BAD_REQUEST, resultado.getStatusCode());
        assertNotNull(resultado.getBody());
        assertEquals(400, resultado.getBody().getStatus());
        assertEquals("Error de validación en los datos ingresados", resultado.getBody().getError());
        assertEquals("El id del usuario es obligatorio", resultado.getBody().getDetails().get("userId"));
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
    void entity_prePersist_debeAsignarValoresPorDefecto() {
        VisaRequest entity = new VisaRequest();

        entity.prePersist();

        assertNotNull(entity.getCreatedAt());
        assertEquals("PENDIENTE", entity.getStatus());
    }

    @Test
    void entity_prePersist_noDebeSobrescribirValoresExistentes() {
        LocalDateTime fecha = LocalDateTime.of(2026, 1, 1, 10, 0);
        VisaRequest entity = crearEntidad(1L, "APROBADA");
        entity.setCreatedAt(fecha);

        entity.prePersist();

        assertEquals(fecha, entity.getCreatedAt());
        assertEquals("APROBADA", entity.getStatus());
    }

    @Test
    void entity_prePersist_debeCorregirEstadoEnBlanco() {
        VisaRequest entity = crearEntidad(1L, "   ");

        entity.prePersist();

        assertEquals("PENDIENTE", entity.getStatus());
    }

    @Test
    void entity_constructorAllArgs_debeGuardarTodosLosCampos() {
        LocalDate inicio = LocalDate.now().plusDays(1);
        LocalDate fin = LocalDate.now().plusDays(10);
        LocalDateTime creacion = LocalDateTime.now();

        VisaRequest entity = new VisaRequest(
                1L,
                2L,
                3L,
                "TURISMO",
                "ARGENTINA",
                "Vacaciones",
                inicio,
                fin,
                "PENDIENTE",
                "Obs",
                creacion
        );

        assertEquals(1L, entity.getId());
        assertEquals(2L, entity.getUserId());
        assertEquals(3L, entity.getIdentityDocumentId());
        assertEquals("TURISMO", entity.getVisaType());
        assertEquals("ARGENTINA", entity.getDestinationCountry());
        assertEquals("Vacaciones", entity.getTravelPurpose());
        assertEquals(inicio, entity.getStartDate());
        assertEquals(fin, entity.getEndDate());
        assertEquals("PENDIENTE", entity.getStatus());
        assertEquals("Obs", entity.getObservations());
        assertEquals(creacion, entity.getCreatedAt());
    }

    @Test
    void visaRequestDto_debeCubrirGettersSettersYValidaciones() {
        VisaRequestDto request = new VisaRequestDto();
        LocalDate inicio = LocalDate.now().plusDays(1);
        LocalDate fin = LocalDate.now().plusDays(20);

        request.setUserId(1L);
        request.setIdentityDocumentId(2L);
        request.setVisaType("TURISMO");
        request.setDestinationCountry("ARGENTINA");
        request.setTravelPurpose("Vacaciones");
        request.setStartDate(inicio);
        request.setEndDate(fin);
        request.setStatus("PENDIENTE");
        request.setObservations("Obs");

        assertEquals(1L, request.getUserId());
        assertEquals(2L, request.getIdentityDocumentId());
        assertEquals("TURISMO", request.getVisaType());
        assertEquals("ARGENTINA", request.getDestinationCountry());
        assertEquals("Vacaciones", request.getTravelPurpose());
        assertEquals(inicio, request.getStartDate());
        assertEquals(fin, request.getEndDate());
        assertEquals("PENDIENTE", request.getStatus());
        assertEquals("Obs", request.getObservations());
    }

    @Test
    void visaRequestDto_vacioDebeDetectarErroresDeValidacion() {
        VisaRequestDto request = new VisaRequestDto();

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<VisaRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("userId")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("identityDocumentId")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("visaType")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("destinationCountry")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("travelPurpose")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("startDate")));
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("endDate")));

        factory.close();
    }

    @Test
    void visaRequestDto_validoNoDebeTenerErroresDeValidacion() {
        VisaRequestDto request = crearRequest("PENDIENTE");

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<VisaRequestDto>> errores = validator.validate(request);

        assertTrue(errores.isEmpty());

        factory.close();
    }

    @Test
    void visaRequestDto_fechaInicioPasadaDebeDetectarError() {
        VisaRequestDto request = crearRequest("PENDIENTE");
        request.setStartDate(LocalDate.now().minusDays(1));

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<VisaRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("startDate")));

        factory.close();
    }

    @Test
    void visaRequestDto_fechaTerminoHoyDebeDetectarError() {
        VisaRequestDto request = crearRequest("PENDIENTE");
        request.setEndDate(LocalDate.now());

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        Validator validator = factory.getValidator();

        Set<ConstraintViolation<VisaRequestDto>> errores = validator.validate(request);

        assertFalse(errores.isEmpty());
        assertTrue(errores.stream().anyMatch(e -> e.getPropertyPath().toString().equals("endDate")));

        factory.close();
    }

    @Test
    void visaResponseDto_debeCubrirConstructorVacioYSetters() {
        VisaResponseDto response = new VisaResponseDto();
        LocalDate inicio = LocalDate.now().plusDays(1);
        LocalDate fin = LocalDate.now().plusDays(15);
        LocalDateTime creacion = LocalDateTime.now();

        response.setId(10L);
        response.setUserId(20L);
        response.setIdentityDocumentId(30L);
        response.setVisaType("TRABAJO");
        response.setDestinationCountry("PERU");
        response.setTravelPurpose("Trabajo temporal");
        response.setStartDate(inicio);
        response.setEndDate(fin);
        response.setStatus("APROBADA");
        response.setObservations("OK");
        response.setCreatedAt(creacion);

        assertEquals(10L, response.getId());
        assertEquals(20L, response.getUserId());
        assertEquals(30L, response.getIdentityDocumentId());
        assertEquals("TRABAJO", response.getVisaType());
        assertEquals("PERU", response.getDestinationCountry());
        assertEquals("Trabajo temporal", response.getTravelPurpose());
        assertEquals(inicio, response.getStartDate());
        assertEquals(fin, response.getEndDate());
        assertEquals("APROBADA", response.getStatus());
        assertEquals("OK", response.getObservations());
        assertEquals(creacion, response.getCreatedAt());
    }

    @Test
    void userBasicDtoIdentityDtoYErrorDto_debenCubrirGettersSettersYBuilder() {
        LocalDateTime fecha = LocalDateTime.now();
        LocalDate vencimiento = LocalDate.now().plusYears(1);

        UserBasicDto user = new UserBasicDto();
        IdentityDocumentBasicDto document = new IdentityDocumentBasicDto();

        ErrorResponseDto error = ErrorResponseDto.builder()
                .timestamp(fecha)
                .status(400)
                .error("Error inicial")
                .details(Map.of("campo", "mensaje"))
                .build();

        user.setId(1L);
        user.setRut("11111111-1");
        user.setName("Sebastian");
        user.setLastName("Monsalve");
        user.setEmail("sebastian@test.cl");
        user.setRole("USER");
        user.setStatus("ACTIVO");
        user.setCreatedAt(fecha);

        document.setId(2L);
        document.setUserId(1L);
        document.setDocumentType("PASAPORTE");
        document.setDocumentNumber("P123456");
        document.setIssuingCountry("CHILE");
        document.setHolderName("Sebastian");
        document.setHolderLastName("Monsalve");
        document.setExpirationDate(vencimiento);
        document.setMinor(false);
        document.setNotarizedAuthorization(true);
        document.setStatus("VALIDADO");
        document.setCreatedAt(fecha);

        error.setError("Error actualizado");
        error.setStatus(500);

        assertEquals(1L, user.getId());
        assertEquals("Sebastian", user.getName());
        assertEquals("ACTIVO", user.getStatus());

        assertEquals(2L, document.getId());
        assertEquals(1L, document.getUserId());
        assertEquals("PASAPORTE", document.getDocumentType());
        assertEquals(vencimiento, document.getExpirationDate());
        assertFalse(document.getMinor());
        assertTrue(document.getNotarizedAuthorization());

        assertEquals(500, error.getStatus());
        assertEquals("Error actualizado", error.getError());
        assertEquals("mensaje", error.getDetails().get("campo"));
    }

    @Test
    void clasesDto_debenPoderInstanciarseParaCoberturaDeClass() throws Exception {
        Object request = Class.forName("com.duoc.sgf.ms_visa.model.dto.VisaRequestDto")
                .getDeclaredConstructor()
                .newInstance();

        Object response = Class.forName("com.duoc.sgf.ms_visa.model.dto.VisaResponseDto")
                .getDeclaredConstructor()
                .newInstance();

        Object user = Class.forName("com.duoc.sgf.ms_visa.model.dto.UserBasicDto")
                .getDeclaredConstructor()
                .newInstance();

        Object document = Class.forName("com.duoc.sgf.ms_visa.model.dto.IdentityDocumentBasicDto")
                .getDeclaredConstructor()
                .newInstance();

        assertNotNull(request);
        assertNotNull(response);
        assertNotNull(user);
        assertNotNull(document);

        assertInstanceOf(VisaRequestDto.class, request);
        assertInstanceOf(VisaResponseDto.class, response);
        assertInstanceOf(UserBasicDto.class, user);
        assertInstanceOf(IdentityDocumentBasicDto.class, document);
    }

    @Test
    void main_debeInvocarSpringApplicationRunSinLevantarContextoReal() {
        String[] args = new String[]{"--spring.profiles.active=test"};

        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            MsVisaApplication.main(args);

            springApplication.verify(() -> SpringApplication.run(MsVisaApplication.class, args));
        }
    }

    @Test
    void application_debePoderInstanciarse() {
        MsVisaApplication application = new MsVisaApplication();

        assertNotNull(application);
    }

    private VisaRequestDto crearRequest(String status) {
        VisaRequestDto request = new VisaRequestDto();
        request.setUserId(1L);
        request.setIdentityDocumentId(2L);
        request.setVisaType("turismo");
        request.setDestinationCountry("argentina");
        request.setTravelPurpose("Vacaciones");
        request.setStartDate(LocalDate.now().plusDays(1));
        request.setEndDate(LocalDate.now().plusDays(10));
        request.setStatus(status);
        request.setObservations("Observación de prueba");
        return request;
    }

    private VisaRequest crearEntidad(Long id, String status) {
        VisaRequest entity = new VisaRequest();
        entity.setId(id);
        entity.setUserId(1L);
        entity.setIdentityDocumentId(2L);
        entity.setVisaType("TURISMO");
        entity.setDestinationCountry("ARGENTINA");
        entity.setTravelPurpose("Vacaciones");
        entity.setStartDate(LocalDate.now().plusDays(1));
        entity.setEndDate(LocalDate.now().plusDays(10));
        entity.setStatus(status);
        entity.setObservations("Observación de prueba");
        entity.setCreatedAt(LocalDateTime.now());
        return entity;
    }

    private VisaResponseDto crearResponse(Long id, String status) {
        return new VisaResponseDto(
                id,
                1L,
                2L,
                "TURISMO",
                "ARGENTINA",
                "Vacaciones",
                LocalDate.now().plusDays(1),
                LocalDate.now().plusDays(10),
                status,
                "Observación de prueba",
                LocalDateTime.now()
        );
    }

    private UserBasicDto crearUsuario(String status) {
        UserBasicDto user = new UserBasicDto();
        user.setId(1L);
        user.setRut("11111111-1");
        user.setName("Sebastian");
        user.setLastName("Monsalve");
        user.setEmail("sebastian@test.cl");
        user.setRole("USER");
        user.setStatus(status);
        user.setCreatedAt(LocalDateTime.now());
        return user;
    }

    private IdentityDocumentBasicDto crearDocumento(Long userId, String status) {
        IdentityDocumentBasicDto document = new IdentityDocumentBasicDto();
        document.setId(2L);
        document.setUserId(userId);
        document.setDocumentType("PASAPORTE");
        document.setDocumentNumber("P123456");
        document.setIssuingCountry("CHILE");
        document.setHolderName("Sebastian");
        document.setHolderLastName("Monsalve");
        document.setExpirationDate(LocalDate.now().plusYears(1));
        document.setMinor(false);
        document.setNotarizedAuthorization(false);
        document.setStatus(status);
        document.setCreatedAt(LocalDateTime.now());
        return document;
    }
}