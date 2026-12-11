-- Ejecutar como postgres en el proyecto de Parking. Solo una vez.
-- No ejecutar si saba_maintenance ya existe sin revisar su configuracion.
BEGIN;
CREATE SCHEMA IF NOT EXISTS maintenance;
REVOKE ALL ON SCHEMA maintenance FROM PUBLIC, anon, authenticated;
CREATE ROLE saba_maintenance LOGIN NOINHERIT NOCREATEDB NOCREATEROLE;
GRANT CONNECT ON DATABASE postgres TO saba_maintenance;
GRANT USAGE, CREATE ON SCHEMA maintenance TO saba_maintenance;
ALTER ROLE saba_maintenance SET search_path TO maintenance, pg_catalog;
COMMIT;
-- Asignar contrasena por separado mediante psql: \password saba_maintenance
-- o ALTER ROLE saba_maintenance PASSWORD 'contraseña-aleatoria' en SQL Editor;
-- no guardar ni compartir consultas con contrasenas.
SELECT has_table_privilege('saba_maintenance','public.parkings','SELECT,INSERT,UPDATE,DELETE') AS acceso_parking,
       has_table_privilege('saba_maintenance','public.parking_equipment','SELECT,INSERT,UPDATE,DELETE') AS acceso_equipos;
-- Deben ser false. No desplegar si alguno es true; revisar privilegios efectivos.
