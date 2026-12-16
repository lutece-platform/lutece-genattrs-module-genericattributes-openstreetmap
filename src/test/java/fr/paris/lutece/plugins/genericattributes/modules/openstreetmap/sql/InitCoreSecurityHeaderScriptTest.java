/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.genericattributes.modules.openstreetmap.sql;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Plays the Liquibase scripts of the module on the security header tables of the core (HSQLDB in MySQL mode, profile
 * lutece-test-hsql), the way Liquibase does it: each changeset once, its sql-check precondition evaluated first (MARK_RAN skips
 * the changeset, WARN records a warning and runs it). New installation: the init script; installed site: the init script of
 * 2.0.x (LUT-34298), then the upgrade script.
 */
public class InitCoreSecurityHeaderScriptTest
{
    private static final Path SCRIPT = Path.of( "src/sql/plugins/genericattributes/modules/openstreetmap/core/init_core_genericattributes-openstreetmap.sql" );
    private static final Path UPGRADE = Path.of( "src/sql/plugins/genericattributes/modules/openstreetmap/upgrade/update_core_genericattributes-openstreetmap-2.0.0-2.1.0.sql" );

    /** init_core_genericattributes-openstreetmap.sql as released in 2.0.0 (LUT-34298), played by the installed sites */
    private static final String INIT_2_0_0 = "-- liquibase formatted sql\n"
            + "-- changeset genericattributes-openstreetmap:init_core_genericattributes-openstreetmap.sql\n"
            + "-- preconditions onFail:MARK_RAN onError:WARN\n"
            + "-- precondition-sql-check expectedResult:0 SELECT COUNT(*) FROM core_admin_security_header WHERE name = 'Content-Security-Policy' AND type = 'page' AND value LIKE '%tile.openstreetmap.org%'\n"
            + "UPDATE core_admin_security_header SET value = REPLACE( value, 'img-src ', 'img-src https://*.tile.openstreetmap.org ' ) WHERE name = 'Content-Security-Policy' AND type = 'page' AND value LIKE '%img-src %';\n"
            + "UPDATE core_admin_security_header SET value = REPLACE( value, 'connect-src ', 'connect-src https://nominatim.openstreetmap.org ' ) WHERE name = 'Content-Security-Policy' AND type = 'page' AND value LIKE '%connect-src %' AND value NOT LIKE '%nominatim.openstreetmap.org%';\n";
    private static final String TILES = "https://*.tile.openstreetmap.org";
    private static final String NOMINATIM = "https://nominatim.openstreetmap.org";
    private static final String CSP = "Content-Security-Policy";

    /** Default Content-Security-Policy of type page of lutece-core 8.1 (init_db_lutece_core.sql) */
    private static final String DEFAULT_CSP = "default-src 'self' https://translate.googleapis.com ; script-src 'self' 'unsafe-inline' "
            + "https://translate-pa.googleapis.com https://translate.googleapis.com https://translate.google.com/; style-src 'self' 'unsafe-inline' "
            + "https://www.gstatic.com; img-src 'self' data: blob: https://translate.google.com/ https://translate.googleapis.com "
            + "https://translate-pa.googleapis.com https://www.gstatic.com https://fonts.gstatic.com https://www.google.com ; connect-src 'self' "
            + "blob: https://translate-pa.googleapis.com https://translate.googleapis.com https://translate.google.com/; object-src 'none'; "
            + "font-src 'self' data:;form-action 'self'; frame-ancestors 'self'; upgrade-insecure-requests";

    private static final AtomicInteger DB_COUNTER = new AtomicInteger( );
    private Connection _connection;
    private final List<String> _listWarnings = new ArrayList<>( );

    @BeforeEach
    public void setUp( ) throws SQLException
    {
        try
        {
            Class.forName( "org.hsqldb.jdbc.JDBCDriver" );
        }
        catch( ClassNotFoundException e )
        {
            assumeTrue( false, "HSQLDB driver not on the classpath (run with -Dlutece-test-hsql)" );
        }
        _connection = DriverManager.getConnection( "jdbc:hsqldb:mem:osmcsp" + DB_COUNTER.incrementAndGet( ) + ";sql.syntax_mys=true", "SA", "" );
        try ( Statement statement = _connection.createStatement( ) )
        {
            // tables of lutece-core (create_db_lutece_core.sql)
            statement.execute( "CREATE TABLE core_admin_security_header ( id_security_header SMALLINT AUTO_INCREMENT NOT NULL, name VARCHAR(60) NOT NULL, "
                    + "value VARCHAR(1024) NOT NULL, description VARCHAR(1024) DEFAULT NULL, type VARCHAR(10) NOT NULL, page_category VARCHAR(25) DEFAULT NULL, "
                    + "is_active SMALLINT DEFAULT 0, PRIMARY KEY (id_security_header) )" );
            statement.execute( "CREATE TABLE core_admin_security_header_config_item ( id_config_item SMALLINT AUTO_INCREMENT NOT NULL, "
                    + "id_security_header SMALLINT NOT NULL, header_custom_value VARCHAR(1024) NULL, url_pattern VARCHAR(1024) NOT NULL, PRIMARY KEY (id_config_item) )" );
        }
    }

    @AfterEach
    public void tearDown( ) throws SQLException
    {
        if ( _connection != null )
        {
            try ( Statement statement = _connection.createStatement( ) )
            {
                statement.execute( "SHUTDOWN" );
            }
            _connection.close( );
        }
    }

    /**
     * Default policy of the core, plus a second policy of type page, a custom value of a URL pattern and a policy of type rest: every
     * policy of type page and every custom value gets both sources once, the policy of type rest is left alone.
     */
    @Test
    public void testDefaultPolicy( ) throws Exception
    {
        int nDefault = insertHeader( CSP, DEFAULT_CSP, "page" );
        int nSecond = insertHeader( CSP, "default-src 'self'; img-src 'self' data:; connect-src 'self'", "page" );
        int nRest = insertHeader( CSP, "frame-ancestors 'none'; img-src 'self'", "rest" );
        int nItem = insertItem( nDefault, "img-src 'self'; connect-src 'self'", "/jsp/site/Portal.jsp?page=forms*" );

        runScript( );

        for ( String strValue : new String [ ] {
                headerValue( nDefault ), headerValue( nSecond ), itemValue( nItem )
        } )
        {
            assertEquals( 1, count( strValue, "img-src " + TILES + " " ), strValue );
            assertEquals( 1, count( strValue, "connect-src " + NOMINATIM + " " ), strValue );
        }
        assertEquals( "frame-ancestors 'none'; img-src 'self'", headerValue( nRest ) );
        assertTrue( _listWarnings.isEmpty( ), _listWarnings.toString( ) );
    }

    /** A policy already holding the sources (second run of the changesets, or sources added by hand) is not changed */
    @Test
    public void testPolicyAlreadyUpToDate( ) throws Exception
    {
        String strValue = "default-src 'self'; img-src " + TILES + " 'self'; connect-src " + NOMINATIM + " 'self'";
        int nHeader = insertHeader( CSP, strValue, "page" );
        int nItem = insertItem( nHeader, strValue, "/jsp/site/*" );

        runScript( );
        runChangesetsAgain( );

        assertEquals( strValue, headerValue( nHeader ) );
        assertEquals( strValue, itemValue( nItem ) );
        assertTrue( _listWarnings.isEmpty( ), _listWarnings.toString( ) );
    }

    /** A policy without img-src nor connect-src (default-src alone) is not changed, and the startup log warns about it */
    @Test
    public void testPolicyWithoutDirective( ) throws Exception
    {
        int nHeader = insertHeader( CSP, "default-src 'self'", "page" );

        runScript( );

        assertEquals( "default-src 'self'", headerValue( nHeader ) );
        assertEquals( 1, _listWarnings.size( ), _listWarnings.toString( ) );
        assertTrue( _listWarnings.get( 0 ).endsWith( ".sql-rev1" ), _listWarnings.toString( ) );
    }

    /** A value of 1000 characters cannot take a source without exceeding the column (1024): it is not changed, and the log warns */
    @Test
    public void testValueTooLong( ) throws Exception
    {
        String strValue = longValue( );
        int nHeader = insertHeader( CSP, strValue, "page" );
        int nItem = insertItem( nHeader, strValue, "/jsp/site/*" );

        runScript( );

        assertEquals( strValue, headerValue( nHeader ) );
        assertEquals( strValue, itemValue( nItem ) );
        assertEquals( 2, _listWarnings.size( ), _listWarnings.toString( ) );
    }

    /**
     * Installed site: the 2.0.0 init script skipped the second policy of type page (one policy already held the tiles) and the custom
     * values; the upgrade script completes them, and does not add the sources twice where they are.
     */
    @Test
    public void testUpgradeOfAnInstalledSite( ) throws Exception
    {
        int nDefault = insertHeader( CSP, DEFAULT_CSP, "page" );
        int nItem = insertItem( nDefault, "img-src 'self'; connect-src 'self'", "/jsp/site/Portal.jsp?page=forms*" );
        play( INIT_2_0_0 );
        int nSecond = insertHeader( CSP, "default-src 'self'; img-src 'self' data:; connect-src 'self'", "page" );

        play( Files.readString( UPGRADE, StandardCharsets.UTF_8 ) );

        for ( String strValue : new String [ ] {
                headerValue( nDefault ), headerValue( nSecond ), itemValue( nItem )
        } )
        {
            assertEquals( 1, count( strValue, TILES ), strValue );
            assertEquals( 1, count( strValue, NOMINATIM ), strValue );
        }
        assertTrue( _listWarnings.isEmpty( ), _listWarnings.toString( ) );
    }

    /** Installed site with a value of 1000 characters: the 2.0.0 init script failed on it; the upgrade script leaves it and warns */
    @Test
    public void testUpgradeWithValueTooLong( ) throws Exception
    {
        String strValue = longValue( );
        int nHeader = insertHeader( CSP, strValue, "page" );
        assertThrows( SQLException.class, ( ) -> play( INIT_2_0_0 ) );

        play( Files.readString( UPGRADE, StandardCharsets.UTF_8 ) );

        assertEquals( strValue, headerValue( nHeader ) );
        assertEquals( 1, _listWarnings.size( ), _listWarnings.toString( ) );
    }

    /** The upgrade script runs the statements of the init script (a new installation and an upgraded site end the same) */
    @Test
    public void testUpgradeRunsTheStatementsOfTheInit( ) throws IOException
    {
        List<Changeset> listInit = parse( Files.readString( SCRIPT, StandardCharsets.UTF_8 ) );
        List<Changeset> listUpgrade = parse( Files.readString( UPGRADE, StandardCharsets.UTF_8 ) );
        assertEquals( listInit.size( ), listUpgrade.size( ) );
        for ( int i = 0; i < listInit.size( ); i++ )
        {
            assertEquals( listInit.get( i ).statements( ), listUpgrade.get( i ).statements( ) );
            assertEquals( listInit.get( i ).precondition( ), listUpgrade.get( i ).precondition( ) );
        }
        assertFalse( Files.readString( SCRIPT, StandardCharsets.UTF_8 ).contains( "ENGINE" ) );
    }

    // ----------------------------------------------------------------------------------------------------------------------------
    // Minimal player of a Liquibase formatted SQL file

    private record Changeset( String id, String onFail, String precondition, int expected, List<String> statements )
    {
    }

    private void runScript( ) throws IOException, SQLException
    {
        play( Files.readString( SCRIPT, StandardCharsets.UTF_8 ) );
    }

    private void play( String strScript ) throws SQLException
    {
        for ( Changeset changeset : parse( strScript ) )
        {
            play( changeset );
        }
    }

    /** Liquibase never runs a changeset twice: the statements alone are run again to prove they are idempotent */
    private void runChangesetsAgain( ) throws IOException, SQLException
    {
        for ( Changeset changeset : parse( Files.readString( SCRIPT, StandardCharsets.UTF_8 ) ) )
        {
            execute( changeset.statements( ) );
        }
    }

    private void play( Changeset changeset ) throws SQLException
    {
        if ( changeset.precondition( ) != null && queryInt( changeset.precondition( ) ) != changeset.expected( ) )
        {
            if ( "MARK_RAN".equals( changeset.onFail( ) ) )
            {
                return;
            }
            if ( "WARN".equals( changeset.onFail( ) ) )
            {
                _listWarnings.add( changeset.id( ) );
            }
            else
            {
                throw new IllegalStateException( "precondition failed: " + changeset.id( ) );
            }
        }
        execute( changeset.statements( ) );
    }

    private void execute( List<String> listStatements ) throws SQLException
    {
        try ( Statement statement = _connection.createStatement( ) )
        {
            for ( String strSql : listStatements )
            {
                statement.executeUpdate( strSql );
            }
        }
    }

    private static List<Changeset> parse( String strScript )
    {
        List<Changeset> list = new ArrayList<>( );
        String strId = null;
        String strOnFail = null;
        String strPrecondition = null;
        int nExpected = 0;
        StringBuilder sbSql = new StringBuilder( );
        for ( String strLine : ( strScript + "\n-- changeset end:end\n" ).split( "\n" ) )
        {
            String strTrim = strLine.trim( );
            if ( strTrim.startsWith( "-- changeset " ) )
            {
                if ( strId != null )
                {
                    list.add( new Changeset( strId, strOnFail, strPrecondition, nExpected, statements( sbSql.toString( ) ) ) );
                }
                strId = strTrim.substring( "-- changeset ".length( ) ).trim( );
                strOnFail = null;
                strPrecondition = null;
                nExpected = 0;
                sbSql.setLength( 0 );
            }
            else if ( strTrim.startsWith( "-- preconditions " ) )
            {
                strOnFail = strTrim.replaceAll( ".*onFail:(\\w+).*", "$1" );
            }
            else if ( strTrim.startsWith( "-- precondition-sql-check " ) )
            {
                String strCheck = strTrim.substring( "-- precondition-sql-check ".length( ) );
                nExpected = Integer.parseInt( strCheck.replaceAll( "^expectedResult:(\\d+).*", "$1" ) );
                strPrecondition = strCheck.replaceAll( "^expectedResult:\\d+\\s+", "" );
            }
            else if ( !strTrim.startsWith( "--" ) )
            {
                sbSql.append( strLine ).append( '\n' );
            }
        }
        return list;
    }

    private static List<String> statements( String strSql )
    {
        List<String> list = new ArrayList<>( );
        for ( String strStatement : strSql.split( ";\\s*\n" ) )
        {
            if ( !strStatement.isBlank( ) )
            {
                list.add( strStatement.trim( ).replaceAll( ";$", "" ) );
            }
        }
        return list;
    }

    // ----------------------------------------------------------------------------------------------------------------------------

    private int insertHeader( String strName, String strValue, String strType ) throws SQLException
    {
        try ( PreparedStatement statement = _connection.prepareStatement(
                "INSERT INTO core_admin_security_header ( name, value, type, page_category, is_active ) VALUES ( ?, ?, ?, 'all', 1 )",
                Statement.RETURN_GENERATED_KEYS ) )
        {
            statement.setString( 1, strName );
            statement.setString( 2, strValue );
            statement.setString( 3, strType );
            statement.executeUpdate( );
            return generatedKey( statement );
        }
    }

    private int insertItem( int nIdHeader, String strValue, String strPattern ) throws SQLException
    {
        try ( PreparedStatement statement = _connection.prepareStatement(
                "INSERT INTO core_admin_security_header_config_item ( id_security_header, header_custom_value, url_pattern ) VALUES ( ?, ?, ? )",
                Statement.RETURN_GENERATED_KEYS ) )
        {
            statement.setInt( 1, nIdHeader );
            statement.setString( 2, strValue );
            statement.setString( 3, strPattern );
            statement.executeUpdate( );
            return generatedKey( statement );
        }
    }

    private static int generatedKey( Statement statement ) throws SQLException
    {
        try ( ResultSet keys = statement.getGeneratedKeys( ) )
        {
            keys.next( );
            return keys.getInt( 1 );
        }
    }

    private String headerValue( int nId ) throws SQLException
    {
        return queryString( "SELECT value FROM core_admin_security_header WHERE id_security_header = " + nId );
    }

    private String itemValue( int nId ) throws SQLException
    {
        return queryString( "SELECT header_custom_value FROM core_admin_security_header_config_item WHERE id_config_item = " + nId );
    }

    private String queryString( String strSql ) throws SQLException
    {
        try ( Statement statement = _connection.createStatement( ); ResultSet result = statement.executeQuery( strSql ) )
        {
            result.next( );
            return result.getString( 1 );
        }
    }

    private int queryInt( String strSql ) throws SQLException
    {
        try ( Statement statement = _connection.createStatement( ); ResultSet result = statement.executeQuery( strSql ) )
        {
            result.next( );
            return result.getInt( 1 );
        }
    }

    /** A policy of 1000 characters with img-src and connect-src */
    private static String longValue( )
    {
        StringBuilder sbValue = new StringBuilder( "img-src 'self'; connect-src 'self'; style-src 'self' " );
        while ( sbValue.length( ) < 1000 )
        {
            sbValue.append( 'x' );
        }
        return sbValue.toString( );
    }

    private static int count( String strValue, String strPart )
    {
        int nCount = 0;
        for ( int nIndex = strValue.indexOf( strPart ); nIndex >= 0; nIndex = strValue.indexOf( strPart, nIndex + 1 ) )
        {
            nCount++;
        }
        return nCount;
    }
}
