-- payment_method and payment_status were stored as enum ordinals (INTEGER).
-- Store them by name instead, so reordering the enums can't corrupt existing rows.
-- Ordinals follow the enum declaration order at the time of this migration.

ALTER TABLE payment
    ALTER COLUMN payment_method TYPE VARCHAR(20)
        USING CASE payment_method
                  WHEN 0 THEN 'CASH'
                  WHEN 1 THEN 'CREDIT_CARD'
                  WHEN 2 THEN 'DEBIT_CARD'
                  WHEN 3 THEN 'PIX'
        END;

ALTER TABLE payment
    ALTER COLUMN payment_status TYPE VARCHAR(20)
        USING CASE payment_status
                  WHEN 0 THEN 'PENDING'
                  WHEN 1 THEN 'PAID'
                  WHEN 2 THEN 'FAILED'
                  WHEN 3 THEN 'CANCELLED'
                  WHEN 4 THEN 'REFUNDED'
        END;
