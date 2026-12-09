\set ON_ERROR_STOP on

BEGIN;

CREATE TABLE IF NOT EXISTS release_initialization (
    id INTEGER PRIMARY KEY,
    initialized_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

LOCK TABLE release_initialization IN EXCLUSIVE MODE;

SELECT EXISTS (
    SELECT 1 FROM release_initialization WHERE id = 1
) AS initialized \gset

\if :initialized

    \echo 'Base de datos ya inicializada. Se conservan los datos.'

\else

    DO $$
    BEGIN
        IF EXISTS (SELECT 1 FROM users)
            OR EXISTS (SELECT 1 FROM product_info)
            OR EXISTS (SELECT 1 FROM product_category)
            OR EXISTS (SELECT 1 FROM order_main)
            OR EXISTS (SELECT 1 FROM product_in_order)
            OR EXISTS (SELECT 1 FROM cart)
        THEN
            RAISE EXCEPTION 'La base contiene datos sin registro de inicializacion';
        END IF;
    END $$;

    \ir import.sql

    INSERT INTO release_initialization (id)
    VALUES (1);

    \echo 'Datos iniciales cargados correctamente.'

\endif

COMMIT;