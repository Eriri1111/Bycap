package com.bycap.gateway.config;

import com.bycap.gateway.dto.CreateBusinessLocationDTO;
import com.bycap.gateway.model.BusinessType;
import com.bycap.gateway.model.LocationStatus;
import com.bycap.gateway.model.MerchantStatus;
import com.bycap.gateway.service.BusinessLocationService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Configuration
public class BusinessLocationSeeder {

    public static final UUID DEFAULT_MERCHANT_ID =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    @PersistenceContext
    private EntityManager entityManager;

    @Bean
    CommandLineRunner seedBusinessLocations(
            BusinessLocationService locationService,
            TransactionTemplate transactionTemplate) {
        return args -> transactionTemplate.executeWithoutResult(status -> {
            ensureDefaultMerchantExists();

            var existing = locationService.listByMerchant(DEFAULT_MERCHANT_ID, null, null);
            if (existing != null && !existing.isEmpty()) {
                return;
            }

            record SeedLocation(
                    String name,
                    String code,
                    BusinessType type,
                    String address,
                    String city,
                    String department,
                    String phone,
                    String email,
                    LocationStatus targetStatus
            ) {}

            List<SeedLocation> seeds = List.of(
                new SeedLocation("Bycap Flagship Valledupar", "VDP-001", BusinessType.STORE, "Carrera 9 #15-40", "Valledupar", "Cesar", "+57 300 100 0001", "vdp001@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Restaurante El Rancho Cesar", "RST-002", BusinessType.RESTAURANT, "Calle 16 #9-20", "Valledupar", "Cesar", "+57 300 100 0002", "rst002@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Sucursal La Paz Centro", "LPZ-003", BusinessType.STORE, "Calle 7 #10-14", "La Paz", "Cesar", "+57 300 100 0003", "lpz003@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Supermercado Guatapurí Express", "SPM-004", BusinessType.SUPERMARKET, "Av. Fundación #18-55", "Valledupar", "Cesar", "+57 300 100 0004", "spm004@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Farmacia Salud del Valle", "PHR-005", BusinessType.PHARMACY, "Carrera 12 #14-08", "Valledupar", "Cesar", "+57 300 100 0005", "phr005@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Estación Combustible Cesar", "GAS-006", BusinessType.GAS_STATION, "Calle 19 #6-32", "Valledupar", "Cesar", "+57 300 100 0006", "gas006@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Fonda Los Juglares", "RST-007", BusinessType.RESTAURANT, "Carrera 4 #16-11", "Valledupar", "Cesar", "+57 300 100 0007", "rst007@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Minimarket Novalito", "SPM-008", BusinessType.SUPERMARKET, "Calle 12 #5-19", "Valledupar", "Cesar", "+57 300 100 0008", "spm008@bycap.co", LocationStatus.INACTIVE),
                new SeedLocation("Kiosco Evento Parque Leyenda", "OTH-009", BusinessType.OTHER, "Cra. 5 #28-01", "Valledupar", "Cesar", "+57 300 100 0009", "oth009@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Boutique Sierra Nevada", "STR-010", BusinessType.STORE, "Calle 15 #8-44", "Valledupar", "Cesar", "+57 300 100 0010", "str010@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Droguería La Paz Norte", "PHR-011", BusinessType.PHARMACY, "Carrera 8 #9-25", "La Paz", "Cesar", "+57 300 100 0011", "phr011@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Estación Servicio Valle Norte", "GAS-012", BusinessType.GAS_STATION, "Calle 17 #11-05", "Valledupar", "Cesar", "+57 300 100 0012", "gas012@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Asadero Parrilla Real", "RST-013", BusinessType.RESTAURANT, "Av. Simón Bolívar #22-10", "Valledupar", "Cesar", "+57 300 100 0013", "rst013@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Despensa Popular 12 de Octubre", "SPM-014", BusinessType.SUPERMARKET, "Carrera 19 #13-60", "Valledupar", "Cesar", "+57 300 100 0014", "spm014@bycap.co", LocationStatus.CLOSED),
                new SeedLocation("Tech & Accesorios Caribe", "STR-015", BusinessType.STORE, "Calle 16A #7-50", "Valledupar", "Cesar", "+57 300 100 0015", "str015@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Punto Recarga & NFC Movil", "OTH-016", BusinessType.OTHER, "Carrera 11 #16-18", "Valledupar", "Cesar", "+57 300 100 0016", "oth016@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Café del Río Guatapurí", "RST-017", BusinessType.RESTAURANT, "Balneario Hurtado Km 2", "Valledupar", "Cesar", "+57 300 100 0017", "rst017@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Botica Vital Cesar", "PHR-018", BusinessType.PHARMACY, "Calle 14 #15-22", "Codazzi", "Cesar", "+57 300 100 0018", "phr018@bycap.co", LocationStatus.INACTIVE),
                new SeedLocation("Estación Los Cortijos", "GAS-019", BusinessType.GAS_STATION, "Salida La Paz Km 4", "Valledupar", "Cesar", "+57 300 100 0019", "gas019@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Tienda Deportiva Cesar Fit", "STR-020", BusinessType.STORE, "Calle 18 #10-12", "Valledupar", "Cesar", "+57 300 100 0020", "str020@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Mercado Central El Mercado", "SPM-021", BusinessType.SUPERMARKET, "Calle 13 #6-45", "Valledupar", "Cesar", "+57 300 100 0021", "spm021@bycap.co", LocationStatus.ACTIVE),
                new SeedLocation("Estación Tap-to-Pay Express", "OTH-022", BusinessType.OTHER, "Carrera 7 #17-09", "La Paz", "Cesar", "+57 300 100 0022", "oth022@bycap.co", LocationStatus.ACTIVE)
            );

            for (SeedLocation s : seeds) {
                CreateBusinessLocationDTO dto = new CreateBusinessLocationDTO(
                        s.name(),
                        s.code(),
                        s.type(),
                        s.address(),
                        s.city(),
                        s.department(),
                        "Colombia",
                        s.phone(),
                        s.email()
                );
                var created = locationService.create(DEFAULT_MERCHANT_ID, dto);
                if (s.targetStatus() != null && s.targetStatus() != LocationStatus.ACTIVE && created.id() != null) {
                    locationService.changeStatus(created.id(), s.targetStatus());
                }
            }
        });
    }

    private void ensureDefaultMerchantExists() {
        Long count = entityManager.createQuery(
                "SELECT COUNT(m) FROM Merchant m WHERE m.id = :id", Long.class)
                .setParameter("id", DEFAULT_MERCHANT_ID)
                .getSingleResult();

        if (count == null || count == 0L) {
            LocalDateTime now = LocalDateTime.now();
            entityManager.createNativeQuery(
                    "INSERT INTO merchants (id, legal_name, commercial_name, tax_id, email, phone, status, created_at, updated_at) " +
                    "VALUES (:id, :legalName, :commercialName, :taxId, :email, :phone, :status, :createdAt, :updatedAt)")
                    .setParameter("id", DEFAULT_MERCHANT_ID)
                    .setParameter("legalName", "Bycap Comercial S.A.S.")
                    .setParameter("commercialName", "Bycap Flagship Store Valledupar")
                    .setParameter("taxId", "901888111-1")
                    .setParameter("email", "contacto@bycap.co")
                    .setParameter("phone", "+57 300 000 0000")
                    .setParameter("status", MerchantStatus.ACTIVE.name())
                    .setParameter("createdAt", now)
                    .setParameter("updatedAt", now)
                    .executeUpdate();
            entityManager.flush();
        }
    }
}