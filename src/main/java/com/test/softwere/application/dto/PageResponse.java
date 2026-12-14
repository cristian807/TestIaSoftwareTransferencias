package com.test.softwere.application.dto;

import java.util.List;

public record PageResponse<T>(List<T> contenido, int pagina, int tamano, long total) {
}
