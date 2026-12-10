-- hourly_rate.vehicle_type was mapped through a converter that wrote the numeric VehicleType code, but the
-- column is VARCHAR(20) and every other table stores the enum name. Rows written by the converter hold the
-- code as text ('1', '2', '3'); rewrite them as names so the column matches the @Enumerated(STRING) mapping.
-- Rows that already hold a name are left alone.

UPDATE hourly_rate
SET vehicle_type = CASE vehicle_type
                       WHEN '1' THEN 'CAR'
                       WHEN '2' THEN 'MOTORCYCLE'
                       WHEN '3' THEN 'TRUCK'
                       ELSE vehicle_type
    END
WHERE vehicle_type IN ('1', '2', '3');
