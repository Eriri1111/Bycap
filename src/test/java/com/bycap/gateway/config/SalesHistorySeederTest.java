package com.bycap.gateway.config;

import com.bycap.gateway.dao.TransactionRepository;
import com.bycap.gateway.model.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias del cargador del historial de ventas de la demo.
 */
@ExtendWith(MockitoExtension.class)
class SalesHistorySeederTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    @Mock
    private TransactionRepository transactionRepository;

    private SalesHistorySeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new SalesHistorySeeder(transactionRepository, "11111111-1111-1111-1111-111111111111");
    }

    @Test
    @DisplayName("El historial cubre los 29 días anteriores a hoy, sin incluir hoy")
    void historyCoversPreviousDays() {
        List<Transaction> history = seeder.buildHistory(TODAY);

        Set<LocalDate> days = history.stream()
                .map(tx -> tx.getCreatedAt().toLocalDate())
                .collect(Collectors.toSet());
        assertEquals(SalesHistorySeeder.HISTORY_DAYS, days.size());
        assertTrue(days.contains(TODAY.minusDays(29)));
        assertTrue(days.contains(TODAY.minusDays(1)));
        assertFalse(days.contains(TODAY));
    }

    @Test
    @DisplayName("Las referencias son únicas y siguen la secuencia BYCAP-HIST-001, 002...")
    void referencesAreUniqueAndSequential() {
        List<Transaction> history = seeder.buildHistory(TODAY);

        assertEquals("BYCAP-HIST-001", history.get(0).getReference());
        assertEquals(history.size(), history.stream().map(Transaction::getReference).distinct().count());
    }

    @Test
    @DisplayName("Mezcla ventas aprobadas y rechazadas, y siempre sale igual")
    void historyIsMixedAndDeterministic() {
        List<Transaction> history = seeder.buildHistory(TODAY);

        assertTrue(history.stream().anyMatch(tx -> tx.getStatus() == Transaction.TransactionStatus.DECLINED));
        assertTrue(history.stream().allMatch(tx -> tx.getStatus() == Transaction.TransactionStatus.APPROVED
                || tx.getStatus() == Transaction.TransactionStatus.DECLINED));
        assertEquals(history.size(), seeder.buildHistory(TODAY).size());
        assertEquals(history.get(10).getAmountInCents(), seeder.buildHistory(TODAY).get(10).getAmountInCents());
    }

    @Test
    @DisplayName("Guarda el historial cuando todavía no existe")
    void seedsWhenHistoryIsMissing() {
        when(transactionRepository.findByReferenceIgnoreCase("BYCAP-HIST-001")).thenReturn(Optional.empty());

        seeder.seed();

        verify(transactionRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("No vuelve a guardar el historial si ya existe")
    void skipsWhenHistoryExists() {
        Transaction existing = seeder.buildHistory(TODAY).get(0);
        when(transactionRepository.findByReferenceIgnoreCase("BYCAP-HIST-001")).thenReturn(Optional.of(existing));

        seeder.seed();

        verify(transactionRepository, never()).saveAll(anyList());
    }
}
