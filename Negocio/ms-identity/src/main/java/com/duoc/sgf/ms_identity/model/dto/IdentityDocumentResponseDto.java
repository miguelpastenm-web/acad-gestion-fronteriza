package com.duoc.sgf.ms_identity.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@Schema(description = "Objeto de respuesta con los datos consolidados y validados de un documento de identidad.")
public class IdentityDocumentResponseDto {

    public IdentityDocumentResponseDto() {
    }

    @Schema(description = "Identificador único interno del documento", example = "42")
    private Long id;

    @Schema(description = "Identificador del usuario dueño del documento", example = "1")
    private Long userId;

    @Schema(description = "Tipo de documento de identidad", example = "PASAPORTE")
    private String documentType;

    @Schema(description = "Número del documento de identidad", example = "ABC123456")
    private String documentNumber;

    @Schema(description = "País que emitió el documento", example = "CHILE")
    private String issuingCountry;

    @Schema(description = "Nombre del titular del documento", example = "Ana")
    private String holderName;

    @Schema(description = "Apellido del titular del documento", example = "Pérez")
    private String holderLastName;

    @Schema(description = "Fecha de vencimiento del documento", example = "2030-12-31")
    private LocalDate expirationDate;

    @Schema(description = "Indica si el titular es menor de edad", example = "false")
    private Boolean minor;

    @Schema(description = "Indica si posee autorización notarial", example = "false")
    private Boolean notarizedAuthorization;

    @Schema(description = "Estado del documento", example = "VALIDADO")
    private String status;

    @Schema(description = "Fecha de creación del registro")
    private LocalDateTime createdAt;
}