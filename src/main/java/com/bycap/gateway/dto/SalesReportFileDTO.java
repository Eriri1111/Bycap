package com.bycap.gateway.dto;

/**
 * Archivo CSV generado con las transacciones de un periodo.
 *
 * @param fileName nombre sugerido para descargar el archivo
 * @param content  contenido del archivo
 */
public record SalesReportFileDTO(
        String fileName,
        String content
) {
}
