ALTER TABLE service_catalog
    ADD COLUMN active boolean NOT NULL DEFAULT true;

ALTER TABLE audience
    ADD COLUMN active boolean NOT NULL DEFAULT true;

-- Local development accounts only. Shared password is documented in README.
UPDATE users
SET password_hash = '$2y$10$Tn1JNG306uAUEtbDru/Sy.n1vcnqNPp6zBE/cUKRaC03d4/ra6.hm'
WHERE password_hash = 'CHANGE_ME';
