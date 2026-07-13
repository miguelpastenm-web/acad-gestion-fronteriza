package com.duoc.sgf.ms_identity.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "DTO de entrada para crear o actualizar un documento de identidad.")
public class IdentityDocumentRequestDto {

    public IdentityDocumentRequestDto() {
    }

    @NotNull(message = "El id del usuario es obligatorio")
    @Schema(description = "Identificador del usuario dueño del documento", example = "1")
    private Long userId;

    @NotBlank(message = "El tipo de documento es obligatorio")
    @Schema(description = "Tipo de documento de identidad", example = "PASAPORTE")
    private String documentType;

    @NotBlank(message = "El número de documento es obligatorio")
    @Schema(description = "Número del documento de identidad", example = "ABC123456")
    private String documentNumber;

    @NotBlank(message = "El país emisor es obligatorio")
    @Schema(description = "País que emitió el documento", example = "CHILE")
    private String issuingCountry;

    @NotBlank(message = "El nombre del titular es obligatorio")
    @Schema(description = "Nombre del titular del documento", example = "Ana")
    private String holderName;

    @NotBlank(message = "El apellido del titular es obligatorio")
    @Schema(description = "Apellido del titular del documento", example = "Pérez")
    private String holderLastName;

    @NotNull(message = "La fecha de vencimiento es obligatoria")
    @FutureOrPresent(message = "La fecha de vencimiento debe ser actual o futura")
    @Schema(description = "Fecha de vencimiento del documento", example = "2030-12-31")
    private LocalDate expirationDate;

    @Schema(description = "Indica si el titular es menor de edad", example = "false")
    private Boolean minor;

    @Schema(description = "Indica si posee autorización notarial", example = "false")
    private Boolean notarizedAuthorization;

    @Schema(description = "Estado del documento", example = "PENDIENTE")
    private String status;
}