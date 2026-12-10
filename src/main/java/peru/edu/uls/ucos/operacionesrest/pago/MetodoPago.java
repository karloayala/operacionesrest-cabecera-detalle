package peru.edu.uls.ucos.operacionesrest.pago;

import java.util.Arrays;

// Métodos de pago aceptados por la tienda.
public enum MetodoPago {
    EFECTIVO,
    TARJETA,
    TRANSFERENCIA,
    YAPE,
    PLIN;

    // Convierte el texto recibido del frontend (sin importar mayúsculas) en un método válido.
    public static MetodoPago desde(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El método de pago es obligatorio.");
        }
        try {
            return MetodoPago.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Método de pago no válido. Usa uno de: " + Arrays.toString(MetodoPago.values()));
        }
    }
}
