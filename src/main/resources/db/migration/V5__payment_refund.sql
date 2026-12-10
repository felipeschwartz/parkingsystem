-- A payment can be refunded after it was PAID. The date and the reason are recorded for auditing.
ALTER TABLE payment ADD COLUMN refund_date TIMESTAMP;
ALTER TABLE payment ADD COLUMN refund_reason VARCHAR(255);
