-- A payment can now settle a subscription contract (initial charge or renewal) instead of a parking session.
-- renewal_end_date is the end date the contract takes on once a renewal payment is PAID; it is NULL for the
-- initial charge. Exactly one of parking_session_id / subscription_contract_id is expected, enforced in code
-- (older rows may have neither, so no CHECK constraint).

ALTER TABLE payment ADD COLUMN subscription_contract_id BIGINT REFERENCES subscription_contract(id);
ALTER TABLE payment ADD COLUMN renewal_end_date DATE;

CREATE INDEX idx_payment_subscription_contract ON payment (subscription_contract_id);
