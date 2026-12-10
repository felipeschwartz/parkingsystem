package com.github.felipeschwartz.parkingsystem;

import com.github.felipeschwartz.parkingsystem.model.enums.VehicleType;
import com.github.felipeschwartz.parkingsystem.repository.HourlyRateRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The other tests let Hibernate generate the schema, so they cannot notice when an entity mapping drifts from
 * the real Flyway migrations. This one builds the schema with Flyway, makes Hibernate validate it against the
 * entities, and lets the dev seeder write to it.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class FlywaySchemaTest {

    @Autowired
    private HourlyRateRepository hourlyRateRepository;

    @Test
    void migrationsShouldMatchTheEntityMappings() {
        // reaching this point means Flyway ran every migration and Hibernate validated the schema
    }

    @Test
    void hourlyRateShouldBeFoundByVehicleTypeOnTheMigratedSchema() {
        for (VehicleType type : VehicleType.values()) {
            assertTrue(hourlyRateRepository.findByVehicleTypeAndActiveTrue(type).isPresent(),
                    "no active hourly rate seeded for " + type);
        }
    }
}
