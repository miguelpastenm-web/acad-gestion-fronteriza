package com.duoc.sgf.ms_health;

import com.duoc.sgf.ms_health.client.IdentityClient;
import com.duoc.sgf.ms_health.client.UserClient;
import com.duoc.sgf.ms_health.config.OpenApiConfig;
import com.duoc.sgf.ms_health.controller.HealthDeclarationController;
import com.duoc.sgf.ms_health.controller.handler.ApiExceptionHandler;
import com.duoc.sgf.ms_health.model.HealthDeclaration;
import com.duoc.sgf.ms_health.model.dto.ErrorResponseDto;
import com.duoc.sgf.ms_health.model.dto.HealthDeclarationRequestDto;
import com.duoc.sgf.ms_health.model.dto.HealthDeclarationResponseDto;
import com.duoc.sgf.ms_health.model.dto.IdentityDocumentBasicDto;
import com.duoc.sgf.ms_health.model.dto.UserBasicDto;
import com.duoc.sgf.ms_health.model.mapper.HealthDeclarationMapper;
import com.duoc.sgf.ms_health.repository.HealthDeclarationRepository;
import com.duoc.sgf.ms_health.service.HealthDeclarationService;
import com.duoc.sgf.ms_health.service.impl.HealthDeclarationServiceImpl;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.SpringApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HealthDeclarationCoverageTest {

	@Mock
	private HealthDeclarationRepository healthDeclarationRepository;

	@Mock
	private HealthDeclarationMapper mapper;

	@Mock
	private UserClient userClient;

	@Mock
	private IdentityClient identityClient;

	@Mock
	private HealthDeclarationService healthDeclarationService;

	@InjectMocks
	private HealthDeclarationServiceImpl healthDeclarationServiceImpl;

	@InjectMocks
	private HealthDeclarationController healthDeclarationController;

	@Test
	void findAll_debeRetornarListaDeDeclaraciones() {
		HealthDeclaration entity = crearEntidad(1L, false, false, "PENDIENTE", "BAJO");
		HealthDeclarationResponseDto dto = crearResponse(1L, false, false, "PENDIENTE", "BAJO");

		when(healthDeclarationRepository.findAll()).thenReturn(List.of(entity));
		when(mapper.toDto(entity)).thenReturn(dto);

		List<HealthDeclarationResponseDto> resultado = healthDeclarationServiceImpl.findAll();

		assertNotNull(resultado);
		assertEquals(1, resultado.size());
		assertEquals(1L, resultado.get(0).getId());

		verify(healthDeclarationRepository).findAll();
		verify(mapper).toDto(entity);
	}

	@Test
	void findById_debeRetornarDeclaracionCuandoExiste() {
		HealthDeclaration entity = crearEntidad(1L, false, false, "PENDIENTE", "BAJO");
		HealthDeclarationResponseDto dto = crearResponse(1L, false, false, "PENDIENTE", "BAJO");

		when(healthDeclarationRepository.findById(1L)).thenReturn(Optional.of(entity));
		when(mapper.toDto(entity)).thenReturn(dto);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.findById(1L);

		assertNotNull(resultado);
		assertEquals(1L, resultado.getId());
		assertEquals("PENDIENTE", resultado.getStatus());

		verify(healthDeclarationRepository).findById(1L);
		verify(mapper).toDto(entity);
	}

	@Test
	void findById_debeLanzarNotFoundCuandoNoExiste() {
		when(healthDeclarationRepository.findById(99L)).thenReturn(Optional.empty());

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.findById(99L));

		assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
		assertEquals("Declaración sanitaria no encontrada", ex.getReason());

		verify(healthDeclarationRepository).findById(99L);
		verify(mapper, never()).toDto(any());
	}

	@Test
	void findByUserId_debeRetornarDeclaracionesDelUsuario() {
		HealthDeclaration entity = crearEntidad(2L, false, true, "EN_REVISION", "MEDIO");
		HealthDeclarationResponseDto dto = crearResponse(2L, false, true, "EN_REVISION", "MEDIO");

		when(healthDeclarationRepository.findByUserId(1L)).thenReturn(List.of(entity));
		when(mapper.toDto(entity)).thenReturn(dto);

		List<HealthDeclarationResponseDto> resultado = healthDeclarationServiceImpl.findByUserId(1L);

		assertEquals(1, resultado.size());
		assertEquals("MEDIO", resultado.get(0).getRiskLevel());

		verify(healthDeclarationRepository).findByUserId(1L);
		verify(mapper).toDto(entity);
	}

	@Test
	void findByStatus_debeBuscarConEstadoEnMayuscula() {
		HealthDeclaration entity = crearEntidad(3L, false, false, "APTO", "BAJO");
		HealthDeclarationResponseDto dto = crearResponse(3L, false, false, "APTO", "BAJO");

		when(healthDeclarationRepository.findByStatus("APTO")).thenReturn(List.of(entity));
		when(mapper.toDto(entity)).thenReturn(dto);

		List<HealthDeclarationResponseDto> resultado = healthDeclarationServiceImpl.findByStatus("apto");

		assertEquals(1, resultado.size());
		assertEquals("APTO", resultado.get(0).getStatus());

		verify(healthDeclarationRepository).findByStatus("APTO");
	}

	@Test
	void create_debeCrearDeclaracionConEstadoPendienteYRiesgoBajo() {
		HealthDeclarationRequestDto request = crearRequest(false, false, null, "completa");
		HealthDeclaration entity = crearEntidad(null, false, false, null, null);
		HealthDeclaration saved = crearEntidad(1L, false, false, "PENDIENTE", "BAJO");
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "PENDIENTE", "BAJO");

		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));
		when(mapper.toEntity(request)).thenReturn(entity);
		when(healthDeclarationRepository.save(any(HealthDeclaration.class))).thenReturn(saved);
		when(mapper.toDto(saved)).thenReturn(response);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.create(request);

		assertNotNull(resultado);
		assertEquals("PENDIENTE", resultado.getStatus());
		assertEquals("BAJO", resultado.getRiskLevel());

		ArgumentCaptor<HealthDeclaration> captor = ArgumentCaptor.forClass(HealthDeclaration.class);
		verify(healthDeclarationRepository).save(captor.capture());

		assertEquals("PENDIENTE", captor.getValue().getStatus());
		assertEquals("BAJO", captor.getValue().getRiskLevel());
		assertEquals("COMPLETA", captor.getValue().getVaccinationStatus());
	}

	@Test
	void create_debeCrearDeclaracionConSintomasComoRiesgoAltoYEstadoMayuscula() {
		HealthDeclarationRequestDto request = crearRequest(true, false, "en_revision", "parcial");
		HealthDeclaration entity = crearEntidad(null, true, false, null, null);
		HealthDeclaration saved = crearEntidad(2L, true, false, "EN_REVISION", "ALTO");
		HealthDeclarationResponseDto response = crearResponse(2L, true, false, "EN_REVISION", "ALTO");

		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDO"));
		when(mapper.toEntity(request)).thenReturn(entity);
		when(healthDeclarationRepository.save(any(HealthDeclaration.class))).thenReturn(saved);
		when(mapper.toDto(saved)).thenReturn(response);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.create(request);

		assertEquals("ALTO", resultado.getRiskLevel());
		assertEquals("EN_REVISION", resultado.getStatus());

		ArgumentCaptor<HealthDeclaration> captor = ArgumentCaptor.forClass(HealthDeclaration.class);
		verify(healthDeclarationRepository).save(captor.capture());

		assertEquals("ALTO", captor.getValue().getRiskLevel());
		assertEquals("EN_REVISION", captor.getValue().getStatus());
		assertEquals("PARCIAL", captor.getValue().getVaccinationStatus());
	}

	@Test
	void create_debeCrearDeclaracionConContactoRecienteComoRiesgoMedio() {
		HealthDeclarationRequestDto request = crearRequest(false, true, "pendiente", "completa");
		HealthDeclaration entity = crearEntidad(null, false, true, null, null);
		HealthDeclaration saved = crearEntidad(3L, false, true, "PENDIENTE", "MEDIO");
		HealthDeclarationResponseDto response = crearResponse(3L, false, true, "PENDIENTE", "MEDIO");

		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));
		when(mapper.toEntity(request)).thenReturn(entity);
		when(healthDeclarationRepository.save(any(HealthDeclaration.class))).thenReturn(saved);
		when(mapper.toDto(saved)).thenReturn(response);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.create(request);

		assertEquals("MEDIO", resultado.getRiskLevel());

		verify(healthDeclarationRepository).save(any(HealthDeclaration.class));
	}

	@Test
	void create_debeLanzarBadRequestCuandoUsuarioNoExiste() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		when(userClient.findById(1L)).thenReturn(null);

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.create(request));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertEquals("El usuario no existe", ex.getReason());

		verify(healthDeclarationRepository, never()).save(any());
		verify(mapper, never()).toEntity(any());
	}

	@Test
	void create_debeLanzarBadRequestCuandoUsuarioEstaInactivo() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		when(userClient.findById(1L)).thenReturn(crearUsuario("INACTIVO"));

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.create(request));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertEquals("El usuario no está activo", ex.getReason());

		verify(identityClient, never()).findById(any());
		verify(healthDeclarationRepository, never()).save(any());
	}

	@Test
	void create_debeLanzarBadRequestCuandoMsUsersFalla() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		when(userClient.findById(1L)).thenThrow(new RuntimeException("servicio caido"));

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.create(request));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertEquals("MS-Users no está disponible o el usuario no existe", ex.getReason());

		verify(healthDeclarationRepository, never()).save(any());
	}

	@Test
	void create_debeLanzarBadRequestCuandoDocumentoNoExiste() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenReturn(null);

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.create(request));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertEquals("El documento de identidad no existe", ex.getReason());

		verify(healthDeclarationRepository, never()).save(any());
	}

	@Test
	void create_debeLanzarBadRequestCuandoDocumentoNoPerteneceAlUsuario() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenReturn(crearDocumento(99L, "VALIDADO"));

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.create(request));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertEquals("El documento no pertenece al usuario indicado", ex.getReason());

		verify(healthDeclarationRepository, never()).save(any());
	}

	@Test
	void create_debeLanzarBadRequestCuandoDocumentoNoEstaValidado() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VENCIDO"));

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.create(request));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertEquals("El documento de identidad no está validado", ex.getReason());

		verify(healthDeclarationRepository, never()).save(any());
	}

	@Test
	void create_debeLanzarBadRequestCuandoMsIdentityFalla() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenThrow(new RuntimeException("identity caido"));

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.create(request));

		assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
		assertEquals("MS-Identity no está disponible o el documento no existe", ex.getReason());

		verify(healthDeclarationRepository, never()).save(any());
	}

	@Test
	void update_debeActualizarDeclaracionCorrectamente() {
		HealthDeclarationRequestDto request = crearRequest(false, true, "aprobada", "completa");
		HealthDeclaration existente = crearEntidad(1L, true, false, "PENDIENTE", "ALTO");
		HealthDeclaration actualizado = crearEntidad(1L, false, true, "APROBADA", "MEDIO");
		HealthDeclarationResponseDto response = crearResponse(1L, false, true, "APROBADA", "MEDIO");

		when(healthDeclarationRepository.findById(1L)).thenReturn(Optional.of(existente));
		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));
		when(healthDeclarationRepository.save(any(HealthDeclaration.class))).thenReturn(actualizado);
		when(mapper.toDto(actualizado)).thenReturn(response);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.update(1L, request);

		assertEquals("APROBADA", resultado.getStatus());
		assertEquals("MEDIO", resultado.getRiskLevel());

		ArgumentCaptor<HealthDeclaration> captor = ArgumentCaptor.forClass(HealthDeclaration.class);
		verify(healthDeclarationRepository).save(captor.capture());

		assertEquals(1L, captor.getValue().getUserId());
		assertEquals(2L, captor.getValue().getIdentityDocumentId());
		assertEquals("APROBADA", captor.getValue().getStatus());
		assertEquals("MEDIO", captor.getValue().getRiskLevel());
	}

	@Test
	void update_debeUsarPendienteCuandoEstadoVieneEnBlanco() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "   ", "completa");
		HealthDeclaration existente = crearEntidad(1L, false, false, "APTO", "BAJO");
		HealthDeclaration actualizado = crearEntidad(1L, false, false, "PENDIENTE", "BAJO");
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "PENDIENTE", "BAJO");

		when(healthDeclarationRepository.findById(1L)).thenReturn(Optional.of(existente));
		when(userClient.findById(1L)).thenReturn(crearUsuario("ACTIVO"));
		when(identityClient.findById(2L)).thenReturn(crearDocumento(1L, "VALIDADO"));
		when(healthDeclarationRepository.save(any(HealthDeclaration.class))).thenReturn(actualizado);
		when(mapper.toDto(actualizado)).thenReturn(response);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.update(1L, request);

		assertEquals("PENDIENTE", resultado.getStatus());

		ArgumentCaptor<HealthDeclaration> captor = ArgumentCaptor.forClass(HealthDeclaration.class);
		verify(healthDeclarationRepository).save(captor.capture());

		assertEquals("PENDIENTE", captor.getValue().getStatus());
	}

	@Test
	void update_debeLanzarNotFoundCuandoNoExiste() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		when(healthDeclarationRepository.findById(99L)).thenReturn(Optional.empty());

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.update(99L, request));

		assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

		verify(userClient, never()).findById(any());
		verify(healthDeclarationRepository, never()).save(any());
	}

	@Test
	void evaluate_debeMarcarNoAptoCuandoTieneSintomas() {
		HealthDeclaration entity = crearEntidad(1L, true, false, "PENDIENTE", "BAJO");
		HealthDeclarationResponseDto response = crearResponse(1L, true, false, "NO_APTO", "ALTO");

		when(healthDeclarationRepository.findById(1L)).thenReturn(Optional.of(entity));
		when(healthDeclarationRepository.save(any(HealthDeclaration.class))).thenReturn(entity);
		when(mapper.toDto(entity)).thenReturn(response);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.evaluate(1L);

		assertEquals("NO_APTO", resultado.getStatus());
		assertEquals("ALTO", resultado.getRiskLevel());
		assertEquals("Declaración rechazada por presencia de síntomas.", entity.getObservations());
	}

	@Test
	void evaluate_debeMarcarEnRevisionCuandoTieneContactoReciente() {
		HealthDeclaration entity = crearEntidad(1L, false, true, "PENDIENTE", "BAJO");
		HealthDeclarationResponseDto response = crearResponse(1L, false, true, "EN_REVISION", "MEDIO");

		when(healthDeclarationRepository.findById(1L)).thenReturn(Optional.of(entity));
		when(healthDeclarationRepository.save(any(HealthDeclaration.class))).thenReturn(entity);
		when(mapper.toDto(entity)).thenReturn(response);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.evaluate(1L);

		assertEquals("EN_REVISION", resultado.getStatus());
		assertEquals("MEDIO", resultado.getRiskLevel());
		assertEquals("Declaración requiere revisión por contacto reciente.", entity.getObservations());
	}

	@Test
	void evaluate_debeMarcarAptoCuandoNoTieneRiesgos() {
		HealthDeclaration entity = crearEntidad(1L, false, false, "PENDIENTE", "BAJO");
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "APTO", "BAJO");

		when(healthDeclarationRepository.findById(1L)).thenReturn(Optional.of(entity));
		when(healthDeclarationRepository.save(any(HealthDeclaration.class))).thenReturn(entity);
		when(mapper.toDto(entity)).thenReturn(response);

		HealthDeclarationResponseDto resultado = healthDeclarationServiceImpl.evaluate(1L);

		assertEquals("APTO", resultado.getStatus());
		assertEquals("BAJO", resultado.getRiskLevel());
		assertEquals("Declaración sanitaria aprobada.", entity.getObservations());
	}

	@Test
	void evaluate_debeLanzarNotFoundCuandoNoExiste() {
		when(healthDeclarationRepository.findById(99L)).thenReturn(Optional.empty());

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.evaluate(99L));

		assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

		verify(healthDeclarationRepository, never()).save(any());
	}

	@Test
	void delete_debeEliminarCuandoExiste() {
		when(healthDeclarationRepository.existsById(1L)).thenReturn(true);

		healthDeclarationServiceImpl.delete(1L);

		verify(healthDeclarationRepository).existsById(1L);
		verify(healthDeclarationRepository).deleteById(1L);
	}

	@Test
	void delete_debeLanzarNotFoundCuandoNoExiste() {
		when(healthDeclarationRepository.existsById(99L)).thenReturn(false);

		ResponseStatusException ex = assertThrows(ResponseStatusException.class,
				() -> healthDeclarationServiceImpl.delete(99L));

		assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());

		verify(healthDeclarationRepository, never()).deleteById(any());
	}

	@Test
	void controller_findAll_debeRetornarOk() {
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "APTO", "BAJO");

		when(healthDeclarationService.findAll()).thenReturn(List.of(response));

		ResponseEntity<List<HealthDeclarationResponseDto>> resultado = healthDeclarationController.findAll();

		assertEquals(HttpStatus.OK, resultado.getStatusCode());
		assertEquals(1, resultado.getBody().size());

		verify(healthDeclarationService).findAll();
	}

	@Test
	void controller_findById_debeRetornarOk() {
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "APTO", "BAJO");

		when(healthDeclarationService.findById(1L)).thenReturn(response);

		ResponseEntity<HealthDeclarationResponseDto> resultado = healthDeclarationController.findById(1L);

		assertEquals(HttpStatus.OK, resultado.getStatusCode());
		assertEquals(1L, resultado.getBody().getId());
	}

	@Test
	void controller_findByUserId_debeRetornarOk() {
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "APTO", "BAJO");

		when(healthDeclarationService.findByUserId(1L)).thenReturn(List.of(response));

		ResponseEntity<List<HealthDeclarationResponseDto>> resultado = healthDeclarationController.findByUserId(1L);

		assertEquals(HttpStatus.OK, resultado.getStatusCode());
		assertEquals(1, resultado.getBody().size());
	}

	@Test
	void controller_findByStatus_debeRetornarOk() {
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "APTO", "BAJO");

		when(healthDeclarationService.findByStatus("APTO")).thenReturn(List.of(response));

		ResponseEntity<List<HealthDeclarationResponseDto>> resultado = healthDeclarationController.findByStatus("APTO");

		assertEquals(HttpStatus.OK, resultado.getStatusCode());
		assertEquals("APTO", resultado.getBody().get(0).getStatus());
	}

	@Test
	void controller_create_debeRetornarCreated() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "PENDIENTE", "BAJO");

		when(healthDeclarationService.create(request)).thenReturn(response);

		ResponseEntity<HealthDeclarationResponseDto> resultado = healthDeclarationController.create(request);

		assertEquals(HttpStatus.CREATED, resultado.getStatusCode());
		assertEquals(1L, resultado.getBody().getId());
	}

	@Test
	void controller_update_debeRetornarOk() {
		HealthDeclarationRequestDto request = crearRequest(false, false, "APTO", "COMPLETA");
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "APTO", "BAJO");

		when(healthDeclarationService.update(1L, request)).thenReturn(response);

		ResponseEntity<HealthDeclarationResponseDto> resultado = healthDeclarationController.update(1L, request);

		assertEquals(HttpStatus.OK, resultado.getStatusCode());
		assertEquals("APTO", resultado.getBody().getStatus());
	}

	@Test
	void controller_evaluate_debeRetornarOk() {
		HealthDeclarationResponseDto response = crearResponse(1L, false, false, "APTO", "BAJO");

		when(healthDeclarationService.evaluate(1L)).thenReturn(response);

		ResponseEntity<HealthDeclarationResponseDto> resultado = healthDeclarationController.evaluate(1L);

		assertEquals(HttpStatus.OK, resultado.getStatusCode());
		assertEquals("APTO", resultado.getBody().getStatus());
	}

	@Test
	void controller_delete_debeRetornarNoContent() {
		doNothing().when(healthDeclarationService).delete(1L);

		ResponseEntity<Void> resultado = healthDeclarationController.delete(1L);

		assertEquals(HttpStatus.NO_CONTENT, resultado.getStatusCode());
		assertNull(resultado.getBody());

		verify(healthDeclarationService).delete(1L);
	}

	@Test
	void mapper_toEntity_debeMapearRequestAEntidad() {
		HealthDeclarationMapper realMapper = new HealthDeclarationMapper();
		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		HealthDeclaration entity = realMapper.toEntity(request);

		assertEquals(1L, entity.getUserId());
		assertEquals(2L, entity.getIdentityDocumentId());
		assertFalse(entity.getHasSymptoms());
		assertFalse(entity.getHasRecentContact());
		assertEquals("COMPLETA", entity.getVaccinationStatus());
		assertEquals("PENDIENTE", entity.getStatus());
		assertEquals("Observación de prueba", entity.getObservations());
	}

	@Test
	void mapper_toDto_debeMapearEntidadAResponse() {
		HealthDeclarationMapper realMapper = new HealthDeclarationMapper();
		HealthDeclaration entity = crearEntidad(1L, false, false, "APTO", "BAJO");

		HealthDeclarationResponseDto dto = realMapper.toDto(entity);

		assertEquals(1L, dto.getId());
		assertEquals(1L, dto.getUserId());
		assertEquals(2L, dto.getIdentityDocumentId());
		assertEquals("APTO", dto.getStatus());
		assertEquals("BAJO", dto.getRiskLevel());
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
		ResponseStatusException ex = new ResponseStatusException(HttpStatus.BAD_REQUEST);

		ResponseEntity<ErrorResponseDto> resultado = handler.handleResponseStatusException(ex);

		assertEquals(HttpStatus.BAD_REQUEST, resultado.getStatusCode());
		assertEquals("Error en la petición", resultado.getBody().getError());
	}

	@Test
	void handler_debeManejarValidationException() {
		ApiExceptionHandler handler = new ApiExceptionHandler();
		HealthDeclarationRequestDto target = new HealthDeclarationRequestDto();

		BeanPropertyBindingResult bindingResult =
				new BeanPropertyBindingResult(target, "healthDeclarationRequestDto");

		bindingResult.addError(new FieldError(
				"healthDeclarationRequestDto",
				"userId",
				"El id del usuario es obligatorio"
		));

		MethodArgumentNotValidException ex =
				new MethodArgumentNotValidException(null, bindingResult);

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
		Exception ex = new RuntimeException("Error inesperado");

		ResponseEntity<ErrorResponseDto> resultado = handler.handleGenericException(ex);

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
		assertNotNull(openAPI.getServers());
		assertEquals("http://localhost:9090", openAPI.getServers().get(0).getUrl());
		assertNotNull(openAPI.getComponents());
		assertTrue(openAPI.getComponents().getSecuritySchemes().containsKey("bearerAuth"));
		assertEquals("bearer",
				openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getScheme());
		assertEquals("JWT",
				openAPI.getComponents().getSecuritySchemes().get("bearerAuth").getBearerFormat());
	}

	@Test
	void entity_prePersist_debeAsignarValoresPorDefecto() {
		HealthDeclaration entity = new HealthDeclaration();
		entity.setUserId(1L);
		entity.setIdentityDocumentId(2L);
		entity.setVaccinationStatus("COMPLETA");

		entity.prePersist();

		assertNotNull(entity.getCreatedAt());
		assertEquals("PENDIENTE", entity.getStatus());
		assertEquals("BAJO", entity.getRiskLevel());
		assertFalse(entity.getHasSymptoms());
		assertFalse(entity.getHasRecentContact());
	}

	@Test
	void entity_prePersist_noDebeSobrescribirValoresExistentes() {
		LocalDateTime fecha = LocalDateTime.of(2026, 1, 1, 10, 30);
		HealthDeclaration entity = crearEntidad(1L, true, true, "APTO", "ALTO");
		entity.setCreatedAt(fecha);

		entity.prePersist();

		assertEquals(fecha, entity.getCreatedAt());
		assertEquals("APTO", entity.getStatus());
		assertEquals("ALTO", entity.getRiskLevel());
		assertTrue(entity.getHasSymptoms());
		assertTrue(entity.getHasRecentContact());
	}

	@Test
	void entity_constructorAllArgs_debeGuardarTodosLosCampos() {
		LocalDateTime fecha = LocalDateTime.now();

		HealthDeclaration entity = new HealthDeclaration(
				10L,
				20L,
				30L,
				false,
				"Sin síntomas",
				true,
				"COMPLETA",
				"MEDIO",
				"EN_REVISION",
				"Obs",
				fecha
		);

		assertEquals(10L, entity.getId());
		assertEquals(20L, entity.getUserId());
		assertEquals(30L, entity.getIdentityDocumentId());
		assertFalse(entity.getHasSymptoms());
		assertTrue(entity.getHasRecentContact());
		assertEquals("MEDIO", entity.getRiskLevel());
		assertEquals("EN_REVISION", entity.getStatus());
		assertEquals(fecha, entity.getCreatedAt());
	}

	@Test
	void dto_requestResponseUserIdentityYError_debenCubrirGettersSettersBuilder() {
		LocalDateTime fecha = LocalDateTime.now();
		LocalDate vencimiento = LocalDate.now().plusYears(1);

		HealthDeclarationRequestDto request = crearRequest(false, false, "PENDIENTE", "COMPLETA");

		HealthDeclarationResponseDto response = new HealthDeclarationResponseDto(
				1L,
				2L,
				3L,
				false,
				"Ninguno",
				false,
				"COMPLETA",
				"BAJO",
				"APTO",
				"OK",
				fecha
		);

		UserBasicDto user = new UserBasicDto();
		user.setId(1L);
		user.setRut("11111111-1");
		user.setName("Ana");
		user.setLastName("Gonzalez");
		user.setEmail("ana@test.cl");
		user.setRole("USER");
		user.setStatus("ACTIVO");
		user.setCreatedAt(fecha);

		IdentityDocumentBasicDto document = new IdentityDocumentBasicDto();
		document.setId(2L);
		document.setUserId(1L);
		document.setDocumentType("PASAPORTE");
		document.setDocumentNumber("P123");
		document.setIssuingCountry("CHILE");
		document.setHolderName("Ana");
		document.setHolderLastName("Gonzalez");
		document.setExpirationDate(vencimiento);
		document.setMinor(false);
		document.setNotarizedAuthorization(false);
		document.setStatus("VALIDADO");
		document.setCreatedAt(fecha);

		ErrorResponseDto error = ErrorResponseDto.builder()
				.timestamp(fecha)
				.status(400)
				.error("Error")
				.details(Map.of("campo", "mensaje"))
				.build();

		assertEquals(1L, request.getUserId());
		assertEquals("PENDIENTE", request.getStatus());
		assertEquals(1L, response.getId());
		assertEquals("BAJO", response.getRiskLevel());
		assertEquals("Ana", user.getName());
		assertEquals("ACTIVO", user.getStatus());
		assertEquals("PASAPORTE", document.getDocumentType());
		assertEquals(vencimiento, document.getExpirationDate());
		assertEquals(400, error.getStatus());
		assertEquals("mensaje", error.getDetails().get("campo"));
	}

	@Test
	void main_debeInvocarSpringApplicationRunSinLevantarContextoReal() {
		String[] args = new String[]{"--spring.profiles.active=test"};

		try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
			MsHealthApplication.main(args);

			springApplication.verify(() -> SpringApplication.run(MsHealthApplication.class, args));
		}
	}

	@Test
	void application_debePoderInstanciarse() {
		MsHealthApplication application = new MsHealthApplication();

		assertNotNull(application);
	}

	private HealthDeclarationRequestDto crearRequest(Boolean sintomas,
													 Boolean contacto,
													 String estado,
													 String vacunacion) {
		HealthDeclarationRequestDto request = new HealthDeclarationRequestDto();
		request.setUserId(1L);
		request.setIdentityDocumentId(2L);
		request.setHasSymptoms(sintomas);
		request.setSymptomsDescription(Boolean.TRUE.equals(sintomas) ? "Fiebre" : "Sin síntomas");
		request.setHasRecentContact(contacto);
		request.setVaccinationStatus(vacunacion);
		request.setStatus(estado);
		request.setObservations("Observación de prueba");
		return request;
	}

	private HealthDeclaration crearEntidad(Long id,
										   Boolean sintomas,
										   Boolean contacto,
										   String estado,
										   String riesgo) {
		HealthDeclaration entity = new HealthDeclaration();
		entity.setId(id);
		entity.setUserId(1L);
		entity.setIdentityDocumentId(2L);
		entity.setHasSymptoms(sintomas);
		entity.setSymptomsDescription(Boolean.TRUE.equals(sintomas) ? "Fiebre" : "Sin síntomas");
		entity.setHasRecentContact(contacto);
		entity.setVaccinationStatus("COMPLETA");
		entity.setRiskLevel(riesgo);
		entity.setStatus(estado);
		entity.setObservations("Observación de prueba");
		entity.setCreatedAt(LocalDateTime.now());
		return entity;
	}

	private HealthDeclarationResponseDto crearResponse(Long id,
													   Boolean sintomas,
													   Boolean contacto,
													   String estado,
													   String riesgo) {
		HealthDeclarationResponseDto response = new HealthDeclarationResponseDto();
		response.setId(id);
		response.setUserId(1L);
		response.setIdentityDocumentId(2L);
		response.setHasSymptoms(sintomas);
		response.setSymptomsDescription(Boolean.TRUE.equals(sintomas) ? "Fiebre" : "Sin síntomas");
		response.setHasRecentContact(contacto);
		response.setVaccinationStatus("COMPLETA");
		response.setRiskLevel(riesgo);
		response.setStatus(estado);
		response.setObservations("Observación de prueba");
		response.setCreatedAt(LocalDateTime.now());
		return response;
	}

	private UserBasicDto crearUsuario(String estado) {
		UserBasicDto user = new UserBasicDto();
		user.setId(1L);
		user.setRut("11111111-1");
		user.setName("Juan");
		user.setLastName("Perez");
		user.setEmail("juan@test.cl");
		user.setRole("USER");
		user.setStatus(estado);
		user.setCreatedAt(LocalDateTime.now());
		return user;
	}

	private IdentityDocumentBasicDto crearDocumento(Long userId, String estado) {
		IdentityDocumentBasicDto document = new IdentityDocumentBasicDto();
		document.setId(2L);
		document.setUserId(userId);
		document.setDocumentType("PASAPORTE");
		document.setDocumentNumber("P123456");
		document.setIssuingCountry("CHILE");
		document.setHolderName("Juan");
		document.setHolderLastName("Perez");
		document.setExpirationDate(LocalDate.now().plusYears(1));
		document.setMinor(false);
		document.setNotarizedAuthorization(false);
		document.setStatus(estado);
		document.setCreatedAt(LocalDateTime.now());
		return document;
	}
}