-- liquibase formatted sql
--
-- Brings a database of the released 2.1.0 to 2.1.1. These changes were first written in update_core_genericattributes-
-- openstreetmap-2.0.0-2.1.0.sql, after 2.1.0 was built: a database already at 2.1.0 never runs a script whose target is 2.1.0 or below.
-- The guards mark a change that is already there as ran.
--
-- Sites installed with 2.0.x or 2.1.0 ran the first version of init_core_genericattributes-openstreetmap.sql (LUT-34298): it stopped when one
-- Content-Security-Policy of type page already held the tiles, ignored the custom values of the header (URL patterns) and did not check
-- the length of the column. These changesets bring them to what the init script now does (LUT-32467).

-- changeset genericattributes-openstreetmap:update_core_genericattributes-openstreetmap-2.1.0-2.1.1.sql
-- preconditions onFail:MARK_RAN onError:WARN
-- comment formerly update_core_genericattributes-openstreetmap-2.0.0-2.1.0.sql
-- The map loads its tiles from *.tile.openstreetmap.org (img-src) and reads the address of a point from nominatim.openstreetmap.org (connect-src):
-- both sources are added to each Content-Security-Policy of type page and to its custom values (URL patterns), otherwise the browser blocks
-- them and the map stays empty. A row is changed only if it has the directive, lacks the source and stays within the 1024 characters of
-- the column: the statements can run again without changing anything more.
UPDATE core_admin_security_header SET value = REPLACE( value, 'img-src ', 'img-src https://*.tile.openstreetmap.org ' )
 WHERE name = 'Content-Security-Policy' AND type = 'page' AND value LIKE '%img-src %' AND value NOT LIKE '%tile.openstreetmap.org%'
 AND CHAR_LENGTH( REPLACE( value, 'img-src ', 'img-src https://*.tile.openstreetmap.org ' ) ) <= 1024;
UPDATE core_admin_security_header SET value = REPLACE( value, 'connect-src ', 'connect-src https://nominatim.openstreetmap.org ' )
 WHERE name = 'Content-Security-Policy' AND type = 'page' AND value LIKE '%connect-src %' AND value NOT LIKE '%nominatim.openstreetmap.org%'
 AND CHAR_LENGTH( REPLACE( value, 'connect-src ', 'connect-src https://nominatim.openstreetmap.org ' ) ) <= 1024;
UPDATE core_admin_security_header_config_item SET header_custom_value = REPLACE( header_custom_value, 'img-src ', 'img-src https://*.tile.openstreetmap.org ' )
 WHERE id_security_header IN ( SELECT id_security_header FROM core_admin_security_header WHERE name = 'Content-Security-Policy' AND type = 'page' )
 AND header_custom_value LIKE '%img-src %' AND header_custom_value NOT LIKE '%tile.openstreetmap.org%'
 AND CHAR_LENGTH( REPLACE( header_custom_value, 'img-src ', 'img-src https://*.tile.openstreetmap.org ' ) ) <= 1024;
UPDATE core_admin_security_header_config_item SET header_custom_value = REPLACE( header_custom_value, 'connect-src ', 'connect-src https://nominatim.openstreetmap.org ' )
 WHERE id_security_header IN ( SELECT id_security_header FROM core_admin_security_header WHERE name = 'Content-Security-Policy' AND type = 'page' )
 AND header_custom_value LIKE '%connect-src %' AND header_custom_value NOT LIKE '%nominatim.openstreetmap.org%'
 AND CHAR_LENGTH( REPLACE( header_custom_value, 'connect-src ', 'connect-src https://nominatim.openstreetmap.org ' ) ) <= 1024;

-- Policies still without a source (no img-src or connect-src directive, or a value that would exceed the 1024 characters of the
-- column) are not changed: the two changesets below only write a warning in the startup log (onFail:WARN), the sources are then
-- added by hand in the back office screen Security header Management of the core (see README). Their statement changes nothing.

-- changeset genericattributes-openstreetmap:update_core_genericattributes-openstreetmap-2.1.0-2.1.1.sql-rev1
-- preconditions onFail:WARN onError:WARN
-- precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM core_admin_security_header WHERE name = 'Content-Security-Policy' AND type = 'page' AND ( value NOT LIKE '%tile.openstreetmap.org%' OR value NOT LIKE '%nominatim.openstreetmap.org%' )
-- comment formerly update_core_genericattributes-openstreetmap-2.0.0-2.1.0.sql-rev1
-- comment WARNING: a Content-Security-Policy of type page lacks https://*.tile.openstreetmap.org (img-src) or https://nominatim.openstreetmap.org (connect-src): add them in Security header Management, otherwise the OpenStreetMap map stays empty
UPDATE core_admin_security_header SET value = value WHERE 1 = 0;

-- changeset genericattributes-openstreetmap:update_core_genericattributes-openstreetmap-2.1.0-2.1.1.sql-rev2
-- preconditions onFail:WARN onError:WARN
-- precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM core_admin_security_header_config_item WHERE id_security_header IN ( SELECT id_security_header FROM core_admin_security_header WHERE name = 'Content-Security-Policy' AND type = 'page' ) AND header_custom_value IS NOT NULL AND ( header_custom_value NOT LIKE '%tile.openstreetmap.org%' OR header_custom_value NOT LIKE '%nominatim.openstreetmap.org%' )
-- comment formerly update_core_genericattributes-openstreetmap-2.0.0-2.1.0.sql-rev2
-- comment WARNING: a custom value (URL pattern) of a Content-Security-Policy of type page lacks https://*.tile.openstreetmap.org (img-src) or https://nominatim.openstreetmap.org (connect-src): add them in Security header Management if the pattern covers a page with a map
UPDATE core_admin_security_header_config_item SET header_custom_value = header_custom_value WHERE 1 = 0;
