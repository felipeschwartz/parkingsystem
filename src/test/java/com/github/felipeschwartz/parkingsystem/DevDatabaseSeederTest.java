package com.github.felipeschwartz.parkingsystem;

import com.github.felipeschwartz.parkingsystem.model.entity.Plan;
import com.github.felipeschwartz.parkingsystem.model.entity.PlanRate;
import com.github.felipeschwartz.parkingsystem.model.enums.VehicleType;
import com.github.felipeschwartz.parkingsystem.repository.PlanRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The dev profile is active in the test configuration, so the seeder has already run against the container. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class DevDatabaseSeederTest {

    @Autowired
    private PlanRepository planRepository;

    @Autowired
    private EntityManager em;

    @Test
    void everySeededPlanShouldHaveOneRatePerVehicleType() {
        em.clear();
        List<Plan> plans = planRepository.findAll();
        assertEquals(3, plans.size());

        Set<VehicleType> allTypes = Arrays.stream(VehicleType.values()).collect(Collectors.toSet());
        for (Plan plan : plans) {
            Set<VehicleType> types = plan.getRates().stream().map(PlanRate::getVehicleType).collect(Collectors.toSet());
            assertEquals(allTypes, types, "rates of plan " + plan.getName());
        }
    }
}
