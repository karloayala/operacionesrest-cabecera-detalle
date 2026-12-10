-- =====================================================================
-- BORRA TODA LA BASE DE DATOS (todas las tablas y todos los datos).
-- NO se puede deshacer. Haz antes una branch de respaldo en Neon.
--
-- Uso: pégalo en el SQL Editor de Neon y pulsa Run.
-- Después arranca el backend con DATOS_PRUEBA=true en el .env:
--   1. Hibernate vuelve a crear todas las tablas (ddl-auto=update).
--   2. config/DatosDePrueba.java carga los datos de prueba.
-- =====================================================================

DROP SCHEMA public CASCADE;
CREATE SCHEMA public;

-- Devuelve los permisos que tenía el esquema original
GRANT ALL ON SCHEMA public TO neondb_owner;
GRANT ALL ON SCHEMA public TO public;
