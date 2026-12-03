CREATE UNIQUE INDEX uq_users_login_lower ON users (lower(login));
CREATE UNIQUE INDEX uq_service_catalog_name_lower ON service_catalog (lower(name_service));
CREATE UNIQUE INDEX uq_audience_number_lower ON audience (lower(number));

CREATE OR REPLACE FUNCTION prevent_last_admin_demotion()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    admin_role_id smallint;
BEGIN
    SELECT id INTO admin_role_id FROM role WHERE name_role = 'ADMIN';
    IF OLD.role_id = admin_role_id AND NEW.role_id <> admin_role_id THEN
        PERFORM pg_advisory_xact_lock(hashtext('service_desk_last_admin'));
        IF (SELECT count(*) FROM users WHERE role_id = admin_role_id) <= 1 THEN
            RAISE EXCEPTION USING
                ERRCODE = '23514',
                CONSTRAINT = 'chk_last_admin',
                MESSAGE = 'At least one administrator is required';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_prevent_last_admin_demotion
BEFORE UPDATE OF role_id ON users
FOR EACH ROW
EXECUTE FUNCTION prevent_last_admin_demotion();
