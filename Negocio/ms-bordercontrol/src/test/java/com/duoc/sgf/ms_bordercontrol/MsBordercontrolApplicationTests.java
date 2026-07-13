package com.duoc.sgf.ms_bordercontrol;

import com.duoc.sgf.ms_bordercontrol.client.HealthClient;
import com.duoc.sgf.ms_bordercontrol.client.IdentityClient;
import com.duoc.sgf.ms_bordercontrol.client.LogisticsClient;
import com.duoc.sgf.ms_bordercontrol.client.UserClient;
import com.duoc.sgf.ms_bordercontrol.client.VisaClient;
import com.duoc.sgf.ms_bordercontrol.config.OpenApiConfig;
import com.duoc.sgf.ms_bordercontrol.controller.BorderControlController;
import com.duoc.sgf.ms_bordercontrol.controller.handler.ApiExceptionHandler;
import com.duoc.sgf.ms_bordercontrol.event.BorderControlEventProducer;
import com.duoc.sgf.ms_bordercontrol.model.BorderControl;
import com.duoc.sgf.ms_bordercontrol.model.dto.AlertBasicDto;
import com.duoc.sgf.ms_bordercontrol.model.dto.BorderControlRequestDto;
import com.duoc.sgf.ms_bordercontrol.model.dto.BorderControlResponseDto;
import com.duoc.sgf.ms_bordercontrol.model.dto.ErrorResponseDto;
import com.duoc.sgf.ms_bordercontrol.model.dto.HealthDeclarationBasicDto;
import com.duoc.sgf.ms_bordercontrol.model.dto.IdentityDocumentBasicDto;
import com.duoc.sgf.ms_bordercontrol.model.dto.LogisticsCheckpointBasicDto;
import com.duoc.sgf.ms_bordercontrol.model.dto.UserBasicDto;
import com.duoc.sgf.ms_bordercontrol.model.dto.VisaRequestBasicDto;
import com.duoc.sgf.ms_bordercontrol.model.mapper.BorderControlMapper;
import com.duoc.sgf.ms_bordercontrol.repository.BorderControlRepository;
import com.duoc.sgf.ms_bordercontrol.service.BorderControlService;
import com.duoc.sgf.ms_bordercontrol.service.impl.BorderControlServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BorderControlCoverageTest {

	@Mock
	private BorderControlRepository repository;

	@Mock
	private BorderControlMapper mapper;

	@Mock
	private UserClient userClient;

	@Mock
	private IdentityClient identityClient;

	@Mock
	private VisaClient visaClient;

	@Mock
	private HealthClient healthClient;

	@Mock
	private LogisticsClient logisticsClient;

	@Mock
	private BorderControlEventProducer eventProducer;

	@InjectMocks
	private BorderControlServiceImpl service;

	@Test
	void debeCrearControlFronterizoCorrectamente() {
		BorderControlRequestDto request = crearRequestValido();
		prepararValidacionesCorrectas();

		BorderControl controlToSave = crearBorderControlSinId();
		BorderControl savedControl = crearBorderControl();
		BorderControlResponseDto responseDto = crearResponseDto();

		when(mapper.toEntity(request)).thenReturn(controlToSave);
		when(repository.save(any(BorderControl.class))).thenReturn(savedControl);
		when(mapper.toDto(savedControl)).thenReturn(responseDto);

		BorderControlResponseDto response = service.create(request);

		assertNotNull(response);
		assertEquals(1L, response.getId());
		assertEquals("AUTORIZADO", response.getStatus());

		verify(mapper).toEntity(request);
		verify(repository).save(any(BorderControl.class));
		verify(mapper).toDto(savedControl);
		verify(eventProducer).publishBorderControlEvent(savedControl);
	}

	@Test
	void debeCrearControlConEstadoYObservacionPorDefecto() {
		BorderControlRequestDto request = crearRequestValido();
		request.setStatus(null);
		request.setObservations("   ");

		prepararValidacionesCorrectas();

		BorderControl controlToSave = crearBorderControlSinId();
		controlToSave.setStatus(null);
		controlToSave.setObservations(null);

		BorderControl savedControl = crearBorderControl();
		savedControl.setStatus("AUTORIZADO");
		savedControl.setObservations("Control fronterizo autorizado correctamente");

		BorderControlResponseDto responseDto = crearResponseDto();
		responseDto.setStatus("AUTORIZADO");
		responseDto.setObservations("Control fronterizo autorizado correctamente");

		when(mapper.toEntity(request)).thenReturn(controlToSave);
		when(repository.save(any(BorderControl.class))).thenReturn(savedControl);
		when(mapper.toDto(savedControl)).thenReturn(responseDto);

		BorderControlResponseDto response = service.create(request);

		assertEquals("AUTORIZADO", response.getStatus());
		assertEquals("Control fronterizo autorizado correctamente", response.getObservations());

		verify(repository).save(argThat(control ->
				"AUTORIZADO".equals(control.getStatus()) &&
						"Control fronterizo autorizado correctamente".equals(control.getObservations())
		));
	}

	@Test
	void debeBuscarControlPorIdCorrectamente() {
		BorderControl borderControl = crearBorderControl();
		BorderControlResponseDto responseDto = crearResponseDto();

		when(repository.findById(1L)).thenReturn(Optional.of(borderControl));
		when(mapper.toDto(borderControl)).thenReturn(responseDto);

		BorderControlResponseDto response = service.findById(1L);

		assertNotNull(response);
		assertEquals(1L, response.getId());

		verify(repository).findById(1L);
		verify(mapper).toDto(borderControl);
	}

	@Test
	void debeLanzarErrorCuandoControlNoExiste() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResponseStatusException.class, () -> service.findById(99L));

		verify(repository).findById(99L);
		verify(mapper, never()).toDto(any(BorderControl.class));
	}

	@Test
	void debeListarTodosLosControles() {
		BorderControl control = crearBorderControl();
		BorderControlResponseDto responseDto = crearResponseDto();

		when(repository.findAll()).thenReturn(List.of(control));
		when(mapper.toDto(control)).thenReturn(responseDto);

		List<BorderControlResponseDto> response = service.findAll();

		assertEquals(1, response.size());
		assertEquals(1L, response.get(0).getId());

		verify(repository).findAll();
		verify(mapper).toDto(control);
	}

	@Test
	void debeBuscarControlesPorUsuario() {
		BorderControl control = crearBorderControl();
		BorderControlResponseDto responseDto = crearResponseDto();

		when(repository.findByUserId(1L)).thenReturn(List.of(control));
		when(mapper.toDto(control)).thenReturn(responseDto);

		List<BorderControlResponseDto> response = service.findByUserId(1L);

		assertEquals(1, response.size());
		assertEquals(1L, response.get(0).getUserId());

		verify(repository).findByUserId(1L);
	}

	@Test
	void debeBuscarControlesPorEstadoEnMayuscula() {
		BorderControl control = crearBorderControl();
		BorderControlResponseDto responseDto = crearResponseDto();

		when(repository.findByStatus("AUTORIZADO")).thenReturn(List.of(control));
		when(mapper.toDto(control)).thenReturn(responseDto);

		List<BorderControlResponseDto> response = service.findByStatus("autorizado");

		assertEquals(1, response.size());
		assertEquals("AUTORIZADO", response.get(0).getStatus());

		verify(repository).findByStatus("AUTORIZADO");
	}

	@Test
	void debeActualizarControlCorrectamente() {
		BorderControlRequestDto request = crearRequestValido();
		prepararValidacionesCorrectas();

		BorderControl existente = crearBorderControl();
		BorderControl actualizado = crearBorderControl();
		BorderControlResponseDto responseDto = crearResponseDto();

		when(repository.findById(1L)).thenReturn(Optional.of(existente));
		when(repository.save(any(BorderControl.class))).thenReturn(actualizado);
		when(mapper.toDto(actualizado)).thenReturn(responseDto);

		BorderControlResponseDto response = service.update(1L, request);

		assertNotNull(response);
		assertEquals(1L, response.getId());
		assertEquals("AUTORIZADO", response.getStatus());

		verify(repository).findById(1L);
		verify(repository).save(any(BorderControl.class));
		verify(eventProducer).publishBorderControlEvent(actualizado);
	}

	@Test
	void debeActualizarControlConEstadoPorDefecto() {
		BorderControlRequestDto request = crearRequestValido();
		request.setStatus(" ");

		prepararValidacionesCorrectas();

		BorderControl existente = crearBorderControl();
		BorderControl actualizado = crearBorderControl();
		BorderControlResponseDto responseDto = crearResponseDto();

		when(repository.findById(1L)).thenReturn(Optional.of(existente));
		when(repository.save(any(BorderControl.class))).thenReturn(actualizado);
		when(mapper.toDto(actualizado)).thenReturn(responseDto);

		service.update(1L, request);

		verify(repository).save(argThat(control -> "AUTORIZADO".equals(control.getStatus())));
	}

	@Test
	void debeLanzarErrorAlActualizarControlInexistente() {
		BorderControlRequestDto request = crearRequestValido();

		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResponseStatusException.class, () -> service.update(99L, request));

		verify(repository).findById(99L);
		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void debeEvaluarControlCorrectamente() {
		BorderControl control = crearBorderControl();
		BorderControl evaluado = crearBorderControl();
		evaluado.setStatus("AUTORIZADO");
		evaluado.setObservations("Evaluación aprobada. El viajero cumple con todos los requisitos.");

		BorderControlResponseDto responseDto = crearResponseDto();
		responseDto.setStatus("AUTORIZADO");
		responseDto.setObservations("Evaluación aprobada. El viajero cumple con todos los requisitos.");

		prepararValidacionesCorrectas();

		when(repository.findById(1L)).thenReturn(Optional.of(control));
		when(repository.save(any(BorderControl.class))).thenReturn(evaluado);
		when(mapper.toDto(evaluado)).thenReturn(responseDto);

		BorderControlResponseDto response = service.evaluate(1L);

		assertNotNull(response);
		assertEquals("AUTORIZADO", response.getStatus());

		verify(repository).findById(1L);
		verify(repository).save(any(BorderControl.class));
		verify(eventProducer).publishBorderControlEvent(evaluado);
	}

	@Test
	void debeLanzarErrorAlEvaluarControlInexistente() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(ResponseStatusException.class, () -> service.evaluate(99L));

		verify(repository).findById(99L);
		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void debeEliminarControlCorrectamente() {
		when(repository.existsById(1L)).thenReturn(true);

		service.delete(1L);

		verify(repository).existsById(1L);
		verify(repository).deleteById(1L);
	}

	@Test
	void debeLanzarErrorAlEliminarControlInexistente() {
		when(repository.existsById(99L)).thenReturn(false);

		assertThrows(ResponseStatusException.class, () -> service.delete(99L));

		verify(repository).existsById(99L);
		verify(repository, never()).deleteById(anyLong());
	}

	@Test
	void noDebeCrearControlSiUsuarioNoExiste() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(null);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
		verify(mapper, never()).toEntity(any());
	}

	@Test
	void noDebeCrearControlSiUsuarioInactivo() {
		BorderControlRequestDto request = crearRequestValido();
		UserBasicDto user = crearUsuarioActivo();
		user.setStatus("INACTIVO");

		when(userClient.findById(1L)).thenReturn(user);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiFallaMsUsers() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenThrow(new RuntimeException("MS Users caído"));

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiDocumentoNoExiste() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(null);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiDocumentoNoPerteneceAlUsuario() {
		BorderControlRequestDto request = crearRequestValido();
		IdentityDocumentBasicDto document = crearDocumentoValidado();
		document.setUserId(999L);

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(document);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiDocumentoNoEstaValidado() {
		BorderControlRequestDto request = crearRequestValido();
		IdentityDocumentBasicDto document = crearDocumentoValidado();
		document.setStatus("PENDIENTE");

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(document);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiFallaMsIdentity() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenThrow(new RuntimeException("MS Identity caído"));

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiVisaNoExiste() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(null);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiVisaNoPerteneceAlUsuario() {
		BorderControlRequestDto request = crearRequestValido();
		VisaRequestBasicDto visa = crearVisaAprobada();
		visa.setUserId(999L);

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(visa);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiVisaNoCorrespondeAlDocumento() {
		BorderControlRequestDto request = crearRequestValido();
		VisaRequestBasicDto visa = crearVisaAprobada();
		visa.setIdentityDocumentId(999L);

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(visa);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiVisaNoEstaAprobada() {
		BorderControlRequestDto request = crearRequestValido();
		VisaRequestBasicDto visa = crearVisaAprobada();
		visa.setStatus("RECHAZADA");

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(visa);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiFallaMsVisa() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenThrow(new RuntimeException("MS Visa caído"));

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiSaludNoExiste() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(crearVisaAprobada());
		when(healthClient.findById(4L)).thenReturn(null);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiSaludNoPerteneceAlUsuario() {
		BorderControlRequestDto request = crearRequestValido();
		HealthDeclarationBasicDto health = crearDeclaracionApta();
		health.setUserId(999L);

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(crearVisaAprobada());
		when(healthClient.findById(4L)).thenReturn(health);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiSaludNoCorrespondeAlDocumento() {
		BorderControlRequestDto request = crearRequestValido();
		HealthDeclarationBasicDto health = crearDeclaracionApta();
		health.setIdentityDocumentId(999L);

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(crearVisaAprobada());
		when(healthClient.findById(4L)).thenReturn(health);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiSaludNoEstaApta() {
		BorderControlRequestDto request = crearRequestValido();
		HealthDeclarationBasicDto health = crearDeclaracionApta();
		health.setStatus("NO_APTO");

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(crearVisaAprobada());
		when(healthClient.findById(4L)).thenReturn(health);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiFallaMsHealth() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(crearVisaAprobada());
		when(healthClient.findById(4L)).thenThrow(new RuntimeException("MS Health caído"));

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiCheckpointNoExiste() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(crearVisaAprobada());
		when(healthClient.findById(4L)).thenReturn(crearDeclaracionApta());
		when(logisticsClient.obtenerPasoFronterizoPorId(5L)).thenReturn(null);

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void noDebeCrearControlSiFallaMsLogistics() {
		BorderControlRequestDto request = crearRequestValido();

		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(crearVisaAprobada());
		when(healthClient.findById(4L)).thenReturn(crearDeclaracionApta());
		when(logisticsClient.obtenerPasoFronterizoPorId(5L)).thenThrow(new RuntimeException("MS Logistics caído"));

		assertThrows(ResponseStatusException.class, () -> service.create(request));

		verify(repository, never()).save(any(BorderControl.class));
	}

	@Test
	void debeConvertirRequestDtoAEntidadConMapperReal() {
		BorderControlMapper realMapper = new BorderControlMapper();
		BorderControlRequestDto dto = crearRequestValido();

		BorderControl entity = realMapper.toEntity(dto);

		assertEquals(1L, entity.getUserId());
		assertEquals(2L, entity.getIdentityDocumentId());
		assertEquals(3L, entity.getVisaRequestId());
		assertEquals(4L, entity.getHealthDeclarationId());
		assertEquals(5L, entity.getLogisticsCheckpointId());
		assertEquals("Funcionario Test", entity.getOfficerName());
		assertEquals("ENTRADA", entity.getMovementType());
		assertEquals("AUTORIZADO", entity.getStatus());
		assertEquals("Control autorizado", entity.getObservations());
	}

	@Test
	void debeConvertirEntidadAResponseDtoConMapperReal() {
		BorderControlMapper realMapper = new BorderControlMapper();
		BorderControl entity = crearBorderControl();

		BorderControlResponseDto dto = realMapper.toDto(entity);

		assertEquals(1L, dto.getId());
		assertEquals(1L, dto.getUserId());
		assertEquals(2L, dto.getIdentityDocumentId());
		assertEquals(3L, dto.getVisaRequestId());
		assertEquals(4L, dto.getHealthDeclarationId());
		assertEquals(5L, dto.getLogisticsCheckpointId());
		assertEquals("Funcionario Test", dto.getOfficerName());
		assertEquals("ENTRADA", dto.getMovementType());
		assertEquals("AUTORIZADO", dto.getStatus());
	}

	@Test
	void debeAsignarFechaYEstadoPorDefectoEnEntidad() {
		BorderControl control = new BorderControl();
		control.setUserId(1L);
		control.setIdentityDocumentId(2L);
		control.setVisaRequestId(3L);
		control.setHealthDeclarationId(4L);
		control.setLogisticsCheckpointId(5L);
		control.setOfficerName("Funcionario Test");
		control.setMovementType("ENTRADA");

		control.prePersist();

		assertNotNull(control.getCreatedAt());
		assertEquals("PENDIENTE", control.getStatus());
	}

	@Test
	void noDebeSobrescribirFechaNiEstadoExistentesEnEntidad() {
		LocalDateTime fecha = LocalDateTime.of(2026, 1, 1, 10, 30);

		BorderControl control = new BorderControl();
		control.setCreatedAt(fecha);
		control.setStatus("AUTORIZADO");

		control.prePersist();

		assertEquals(fecha, control.getCreatedAt());
		assertEquals("AUTORIZADO", control.getStatus());
	}

	@Test
	void debeManejarResponseStatusException() {
		ApiExceptionHandler handler = new ApiExceptionHandler();

		ResponseStatusException ex = new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Control no encontrado"
		);

		ResponseEntity<ErrorResponseDto> response = handler.handleResponseStatusException(ex);

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		assertNotNull(response.getBody());
		assertEquals(404, response.getBody().getStatus());
		assertEquals("Control no encontrado", response.getBody().getError());
		assertNotNull(response.getBody().getTimestamp());
	}

	@Test
	void debeManejarExcepcionGenerica() {
		ApiExceptionHandler handler = new ApiExceptionHandler();

		ResponseEntity<ErrorResponseDto> response = handler.handleGenericException(
				new RuntimeException("Error")
		);

		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
		assertNotNull(response.getBody());
		assertEquals(500, response.getBody().getStatus());
		assertEquals("Error interno del servidor fronterizo. Contacte al administrador.", response.getBody().getError());
		assertNotNull(response.getBody().getTimestamp());
	}

	@Test
	void debeCrearConfiguracionOpenApi() {
		OpenApiConfig config = new OpenApiConfig();

		OpenAPI openAPI = config.customOpenAPI();

		assertNotNull(openAPI);
		assertEquals("http://localhost:9090", openAPI.getServers().get(0).getUrl());
		assertTrue(openAPI.getComponents().getSecuritySchemes().containsKey("bearerAuth"));
		assertFalse(openAPI.getSecurity().isEmpty());
	}

	@Test
	void debeProbarControllerCompleto() {
		BorderControlService controllerService = mock(BorderControlService.class);
		KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
		BorderControlController controller = new BorderControlController(controllerService, kafkaTemplate);

		BorderControlRequestDto request = crearRequestValido();
		BorderControlResponseDto responseDto = crearResponseDto();

		when(controllerService.findAll()).thenReturn(List.of(responseDto));
		when(controllerService.findById(1L)).thenReturn(responseDto);
		when(controllerService.findByUserId(1L)).thenReturn(List.of(responseDto));
		when(controllerService.findByStatus("AUTORIZADO")).thenReturn(List.of(responseDto));
		when(controllerService.create(request)).thenReturn(responseDto);
		when(controllerService.update(1L, request)).thenReturn(responseDto);
		when(controllerService.evaluate(1L)).thenReturn(responseDto);

		assertEquals(HttpStatus.OK, controller.findAll().getStatusCode());
		assertEquals(HttpStatus.OK, controller.findById(1L).getStatusCode());
		assertEquals(HttpStatus.OK, controller.findByUserId(1L).getStatusCode());
		assertEquals(HttpStatus.OK, controller.findByStatus("AUTORIZADO").getStatusCode());
		assertEquals(HttpStatus.CREATED, controller.create(request).getStatusCode());
		assertEquals(HttpStatus.OK, controller.update(1L, request).getStatusCode());
		assertEquals(HttpStatus.OK, controller.evaluate(1L).getStatusCode());
		assertEquals(HttpStatus.NO_CONTENT, controller.delete(1L).getStatusCode());

		verify(controllerService).findAll();
		verify(controllerService).findById(1L);
		verify(controllerService).findByUserId(1L);
		verify(controllerService).findByStatus("AUTORIZADO");
		verify(controllerService).create(request);
		verify(controllerService).update(1L, request);
		verify(controllerService).evaluate(1L);
		verify(controllerService).delete(1L);
		verify(kafkaTemplate).send("border-events", responseDto);
	}

	@Test
	void debePublicarEventoKafka() {
		KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
		ObjectMapper objectMapper = new ObjectMapper();
		objectMapper.findAndRegisterModules();

		BorderControlEventProducer producer = new BorderControlEventProducer(kafkaTemplate, objectMapper);

		producer.publishBorderControlEvent(crearBorderControl());

		verify(kafkaTemplate).send(eq("border-control-events"), contains("Control fronterizo registrado"));
		verify(kafkaTemplate).send(eq("border-events"), contains("AUTORIZADO"));
	}

	@Test
	void noDebeLanzarErrorSiFallaEventoKafka() throws Exception {
		KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
		ObjectMapper objectMapper = mock(ObjectMapper.class);

		BorderControlEventProducer producer = new BorderControlEventProducer(kafkaTemplate, objectMapper);
		BorderControl control = crearBorderControl();

		when(objectMapper.writeValueAsString(control)).thenThrow(new RuntimeException("Error JSON"));

		assertDoesNotThrow(() -> producer.publishBorderControlEvent(control));

		verify(kafkaTemplate).send(eq("border-control-events"), contains("Control fronterizo registrado"));
		verify(kafkaTemplate, never()).send(eq("border-events"), anyString());
	}

	@Test
	void debeUsarGettersYSettersDeDtosBasicos() {
		UserBasicDto user = crearUsuarioActivo();
		IdentityDocumentBasicDto document = crearDocumentoValidado();
		VisaRequestBasicDto visa = crearVisaAprobada();
		HealthDeclarationBasicDto health = crearDeclaracionApta();
		LogisticsCheckpointBasicDto checkpoint = crearCheckpointValido();

		AlertBasicDto alert = new AlertBasicDto();
		alert.setTipoAlerta("CONTROL");
		alert.setMotivo("Sin motivo");
		alert.setActiva(true);

		assertEquals("ACTIVO", user.getStatus());
		assertEquals("VALIDADO", document.getStatus());
		assertEquals("APROBADA", visa.getStatus());
		assertEquals("APTO", health.getStatus());
		assertEquals("OPERATIVO", checkpoint.getEstadoOperativo());
		assertTrue(alert.isActiva());
	}

	@Test
	void debeEjecutarMainSinLevantarSpringReal() {
		try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
			ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);

			springApplication
					.when(() -> SpringApplication.run(
							eq(MsBorderControlApplication.class),
							any(String[].class)
					))
					.thenReturn(context);

			MsBorderControlApplication.main(new String[]{});

			springApplication.verify(() -> SpringApplication.run(
					eq(MsBorderControlApplication.class),
					any(String[].class)
			));
		}
	}

	private BorderControlRequestDto crearRequestValido() {
		BorderControlRequestDto request = new BorderControlRequestDto();
		request.setUserId(1L);
		request.setIdentityDocumentId(2L);
		request.setVisaRequestId(3L);
		request.setHealthDeclarationId(4L);
		request.setLogisticsCheckpointId(5L);
		request.setOfficerName("Funcionario Test");
		request.setMovementType("ENTRADA");
		request.setStatus("AUTORIZADO");
		request.setObservations("Control autorizado");
		return request;
	}

	private BorderControl crearBorderControlSinId() {
		BorderControl borderControl = new BorderControl();
		borderControl.setUserId(1L);
		borderControl.setIdentityDocumentId(2L);
		borderControl.setVisaRequestId(3L);
		borderControl.setHealthDeclarationId(4L);
		borderControl.setLogisticsCheckpointId(5L);
		borderControl.setOfficerName("Funcionario Test");
		borderControl.setMovementType("ENTRADA");
		borderControl.setStatus("AUTORIZADO");
		borderControl.setObservations("Control autorizado");
		return borderControl;
	}

	private BorderControl crearBorderControl() {
		BorderControl borderControl = new BorderControl();
		borderControl.setId(1L);
		borderControl.setUserId(1L);
		borderControl.setIdentityDocumentId(2L);
		borderControl.setVisaRequestId(3L);
		borderControl.setHealthDeclarationId(4L);
		borderControl.setLogisticsCheckpointId(5L);
		borderControl.setOfficerName("Funcionario Test");
		borderControl.setMovementType("ENTRADA");
		borderControl.setStatus("AUTORIZADO");
		borderControl.setObservations("Control autorizado");
		borderControl.setCreatedAt(LocalDateTime.now());
		return borderControl;
	}

	private BorderControlResponseDto crearResponseDto() {
		BorderControlResponseDto response = new BorderControlResponseDto();
		response.setId(1L);
		response.setUserId(1L);
		response.setIdentityDocumentId(2L);
		response.setVisaRequestId(3L);
		response.setHealthDeclarationId(4L);
		response.setLogisticsCheckpointId(5L);
		response.setOfficerName("Funcionario Test");
		response.setMovementType("ENTRADA");
		response.setStatus("AUTORIZADO");
		response.setObservations("Control autorizado");
		response.setCreatedAt(LocalDateTime.now());
		return response;
	}

	private void prepararValidacionesCorrectas() {
		when(userClient.findById(1L)).thenReturn(crearUsuarioActivo());
		when(identityClient.findById(2L)).thenReturn(crearDocumentoValidado());
		when(visaClient.findById(3L)).thenReturn(crearVisaAprobada());
		when(healthClient.findById(4L)).thenReturn(crearDeclaracionApta());
		when(logisticsClient.obtenerPasoFronterizoPorId(5L)).thenReturn(crearCheckpointValido());
	}

	private UserBasicDto crearUsuarioActivo() {
		UserBasicDto user = new UserBasicDto();
		user.setId(1L);
		user.setRut("12345678-9");
		user.setName("Juan");
		user.setLastName("Perez");
		user.setEmail("juan.perez@test.com");
		user.setRole("USUARIO");
		user.setStatus("ACTIVO");
		user.setCreatedAt(LocalDateTime.now());
		return user;
	}

	private IdentityDocumentBasicDto crearDocumentoValidado() {
		IdentityDocumentBasicDto document = new IdentityDocumentBasicDto();
		document.setId(2L);
		document.setUserId(1L);
		document.setDocumentType("PASAPORTE");
		document.setDocumentNumber("ABC123456");
		document.setIssuingCountry("CHILE");
		document.setHolderName("Juan");
		document.setHolderLastName("Perez");
		document.setExpirationDate(LocalDate.now().plusYears(2));
		document.setMinor(false);
		document.setNotarizedAuthorization(false);
		document.setStatus("VALIDADO");
		document.setCreatedAt(LocalDateTime.now());
		return document;
	}

	private VisaRequestBasicDto crearVisaAprobada() {
		VisaRequestBasicDto visa = new VisaRequestBasicDto();
		visa.setId(3L);
		visa.setUserId(1L);
		visa.setIdentityDocumentId(2L);
		visa.setVisaType("TURISMO");
		visa.setDestinationCountry("ARGENTINA");
		visa.setTravelPurpose("VACACIONES");
		visa.setStartDate(LocalDate.now().plusDays(1));
		visa.setEndDate(LocalDate.now().plusDays(15));
		visa.setStatus("APROBADA");
		visa.setObservations("Visa aprobada");
		visa.setCreatedAt(LocalDateTime.now());
		return visa;
	}

	private HealthDeclarationBasicDto crearDeclaracionApta() {
		HealthDeclarationBasicDto health = new HealthDeclarationBasicDto();
		health.setId(4L);
		health.setUserId(1L);
		health.setIdentityDocumentId(2L);
		health.setHasSymptoms(false);
		health.setSymptomsDescription("Sin síntomas");
		health.setHasRecentContact(false);
		health.setVaccinationStatus("COMPLETA");
		health.setRiskLevel("BAJO");
		health.setStatus("APTO");
		health.setObservations("Declaración apta");
		health.setCreatedAt(LocalDateTime.now());
		return health;
	}

	private LogisticsCheckpointBasicDto crearCheckpointValido() {
		LogisticsCheckpointBasicDto checkpoint = new LogisticsCheckpointBasicDto();
		checkpoint.setId(5L);
		checkpoint.setName("Paso Los Libertadores");
		checkpoint.setDireccion("Ruta Internacional 60");
		checkpoint.setEstadoOperativo("OPERATIVO");
		checkpoint.setCantPersonMax(100);
		checkpoint.setGuardPerson(10);
		return checkpoint;
	}
}