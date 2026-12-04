package com.bycap.gateway.config;

import com.bycap.gateway.dao.TransactionRepository;
import com.bycap.gateway.model.Transaction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Carga un historial de ventas de los últimos 29 días para que los reportes
 * tengan datos que mostrar en la demo.
 *
 * <p>Corre cuando la aplicación ya arrancó, después de {@link DataSeeder}, y
 * solo una vez: si ya existe la referencia {@code BYCAP-HIST-001} no hace nada.
 * Los datos siempre salen iguales porque se calculan con fórmulas fijas y no
 * al azar. No corre con el perfil {@code postgres} para no llenar una base
 * real con ventas de ejemplo.</p>
 */
@Component
@Profile("!postgres")
public class SalesHistorySeeder {

    static final String REFERENCE_PREFIX = "BYCAP-HIST-";
    static final int HISTORY_DAYS = 29;

    private static final String[][] CUSTOMERS = {
            {"Laura Gomez", "laura.gomez@gmail.com"},
            {"Carlos Ruiz", "carlos.ruiz@outlook.com"},
            {"Sofia Castro", "sofia.castro@gmail.com"},
            {"Andres Perez", "andres.perez@empresa.co"},
            {"Daniel Ortiz", "daniel.ortiz@icloud.com"},
            {"Paula Diaz", "paula.diaz@gmail.com"},
            {"Juliana Rojas", "juliana.rojas@gmail.com"},
            {"Mateo Vargas", "mateo.vargas@hotmail.com"}
    };
    private static final String[] METHODS = {"NFC", "CARD", "NEQUI", "PSE"};

    private final TransactionRepository transactionRepository;
    private final UUID merchantId;

    /**
     * Crea el cargador del historial de ventas.
     *
     * @param transactionRepository repositorio de transacciones
     * @param merchantId            id del comercio por defecto
     */
    public SalesHistorySeeder(TransactionRepository transactionRepository,
                              @Value("${bycap.merchant.default-id:11111111-1111-1111-1111-111111111111}") String merchantId) {
        this.transactionRepository = transactionRepository;
        this.merchantId = UUID.fromString(merchantId);
    }

    /**
     * Guarda el historial si todavía no existe.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void seed() {
        if (transactionRepository.findByReferenceIgnoreCase(REFERENCE_PREFIX + "001").isPresent()) {
            return;
        }
        transactionRepository.saveAll(buildHistory(LocalDate.now()));
    }

    /**
     * Arma entre una y tres ventas por día para los días anteriores a {@code today}.
     *
     * <p>Cerca de una de cada nueve sale rechazada y el resto aprobadas.</p>
     *
     * @param today día actual, que no se incluye
     * @return transacciones del historial, de la más antigua a la más reciente
     */
    List<Transaction> buildHistory(LocalDate today) {
        List<Transaction> history = new ArrayList<>();
        int sequence = 0;
        for (int daysAgo = HISTORY_DAYS; daysAgo >= 1; daysAgo--) {
            int salesOfDay = 1 + (daysAgo * 7) % 3;
            for (int k = 0; k < salesOfDay; k++) {
                sequence++;
                history.add(buildSale(sequence, today.minusDays(daysAgo)));
            }
        }
        return history;
    }

    private Transaction buildSale(int sequence, LocalDate day) {
        String[] customer = CUSTOMERS[(sequence * 3) % CUSTOMERS.length];
        String method = METHODS[(sequence * 5) % METHODS.length];
        long amountInCents = (5 + (sequence * 37L) % 40) * 1_000_000L;
        String reference = REFERENCE_PREFIX + String.format("%03d", sequence);

        Transaction sale = new Transaction(null, merchantId, reference, amountInCents, "COP", method,
                customer[1], customer[0]);
        sale.setGatewayTransactionId("wompi_" + method.toLowerCase() + "_hist" + String.format("%03d", sequence));
        if (sequence % 9 == 0) {
            sale.markAsDeclined();
        } else {
            sale.markAsApproved();
        }
        sale.setCreatedAt(day.atTime(8 + (sequence * 5) % 12, (sequence * 13) % 60));
        return sale;
    }
}
