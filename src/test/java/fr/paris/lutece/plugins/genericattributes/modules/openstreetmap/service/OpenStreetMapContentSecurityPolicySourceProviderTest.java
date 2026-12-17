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
package fr.paris.lutece.plugins.genericattributes.modules.openstreetmap.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.portal.service.securityheader.ContentSecurityPolicyMerger;
import fr.paris.lutece.portal.service.securityheader.ContentSecurityPolicySource;
import fr.paris.lutece.portal.service.util.AppLogService;

/**
 * Content-Security-Policy sources declared by the module (LUT-36145 extension point of the core): derived from the configured tile and
 * geocoding URLs (scheme, host and port only), accepted by the core and merged into its policies without duplicating the hosts written by
 * the Liquibase scripts (LUT-36150).
 */
public class OpenStreetMapContentSecurityPolicySourceProviderTest
{
    private static final Path PLUGIN_XML = Path.of( "webapp/WEB-INF/plugins/genericattributes-openstreetmap.xml" );
    private static final Path PROPERTIES = Path.of( "webapp/WEB-INF/conf/plugins/form-openstreetmap.properties" );
    private static final String TILES = "https://*.tile.openstreetmap.org";
    private static final String NOMINATIM = "https://nominatim.openstreetmap.org";
    private static final String IMG = OpenStreetMapContentSecurityPolicySourceProvider.DIRECTIVE_TILES;
    private static final String CONNECT = OpenStreetMapContentSecurityPolicySourceProvider.DIRECTIVE_GEOCODER;
    // A page policy as the Liquibase scripts of the module leave it (the hosts are inserted right after the directive name)
    private static final String STORED_POLICY = "default-src 'self'; img-src https://*.tile.openstreetmap.org 'self' data:; "
            + "connect-src https://nominatim.openstreetmap.org 'self'; object-src 'none'";

    private static Map<String, List<String>> sources( String strTilesUrl, String strGeocoderUrl )
    {
        return new OpenStreetMapContentSecurityPolicySourceProvider( strTilesUrl, strGeocoderUrl ).getSources( );
    }

    private static List<String> tiles( String strUrl )
    {
        return OpenStreetMapContentSecurityPolicySourceProvider.toSources( IMG, strUrl );
    }

    private static List<ContentSecurityPolicySource> coreSources( Map<String, List<String>> mapSources )
    {
        List<ContentSecurityPolicySource> listSources = new ArrayList<>( );
        mapSources.forEach( ( strDirective, listValues ) -> listValues.forEach( strSource -> {
            assertNull( ContentSecurityPolicyMerger.validate( strDirective, strSource ), strDirective + " " + strSource );
            listSources.add( new ContentSecurityPolicySource( GenericAttributesOpenStreetMapPlugin.PLUGIN_NAME, strDirective, strSource ) );
        } ) );
        return listSources;
    }

    private static List<String> values( String strPolicy, String strDirective )
    {
        Matcher directive = Pattern.compile( "(?:^|;\\s*)" + strDirective + " ([^;]*)" ).matcher( strPolicy );
        assertTrue( directive.find( ), strPolicy );
        return List.of( directive.group( 1 ).trim( ).split( "\\s+" ) );
    }

    /** The defaults of the code: the OpenStreetMap tiles in img-src, Nominatim in connect-src */
    @Test
    public void testDefaultSources( )
    {
        Map<String, List<String>> mapSources = sources( OpenStreetMapProvider.DEFAULT_TILES_URL, OpenStreetMapProvider.DEFAULT_GEOCODER_URL );
        assertEquals( Map.of( IMG, List.of( TILES ), CONNECT, List.of( NOMINATIM ) ), mapSources );
    }

    /** The values shipped in the properties file are the defaults of the code */
    @Test
    public void testShippedPropertiesAreTheDefaults( ) throws IOException
    {
        String strProperties = Files.readString( PROPERTIES, StandardCharsets.ISO_8859_1 );
        assertTrue( strProperties.contains( OpenStreetMapProvider.PROPERTY_TILES_URL + "=" + OpenStreetMapProvider.DEFAULT_TILES_URL ) );
        assertTrue( strProperties.contains( OpenStreetMapProvider.PROPERTY_GEOCODER_URL + "=" + OpenStreetMapProvider.DEFAULT_GEOCODER_URL ) );
    }

    /** Only the scheme and the host: never the path, the query, the fragment or the user information, in lower case */
    @Test
    public void testUrlWithPath( )
    {
        assertEquals( List.of( "https://tiles.example.org" ), tiles( "https://Tiles.Example.org/osm/{z}/{x}/{y}.png?key=abc#map" ) );
        assertEquals( List.of( "https://tiles.example.org" ), tiles( "HTTPS://user:secret@tiles.example.org/osm/{z}/{x}/{y}.png" ) );
        assertEquals( List.of( "https://geo.example.org" ), OpenStreetMapContentSecurityPolicySourceProvider.toSources( CONNECT, "https://geo.example.org/nominatim/" ) );
        // scheme-relative URL: the host alone, the page scheme applies
        assertEquals( List.of( "tiles.example.org" ), tiles( "//tiles.example.org/{z}/{x}/{y}.png" ) );
    }

    /** A custom port is kept, an invalid one gives no source */
    @Test
    public void testCustomPort( )
    {
        assertEquals( Map.of( IMG, List.of( "https://tiles.example.org:8443" ), CONNECT, List.of( "http://localhost:8080" ) ),
                sources( "https://tiles.example.org:8443/osm/{z}/{x}/{y}.png", "http://localhost:8080/nominatim" ) );
        assertEquals( List.of( "https://*.tiles.example.org:8443" ), tiles( "https://{s}.tiles.example.org:8443/{z}/{x}/{y}.png" ) );
        assertEquals( List.of( ), tiles( "https://tiles.example.org:99999/{z}/{x}/{y}.png" ) );
        assertEquals( List.of( ), tiles( "https://tiles.example.org:abc/{z}/{x}/{y}.png" ) );
    }

    /**
     * The Leaflet placeholder {s}: the whole first label becomes *.host; inside a label, the map does not set the option subdomains, so the
     * sources are the hosts of the Leaflet default subdomains a, b, c
     */
    @Test
    public void testSubdomainPlaceholder( )
    {
        assertEquals( List.of( TILES ), tiles( OpenStreetMapProvider.DEFAULT_TILES_URL ) );
        assertEquals( List.of( "https://*.example.org" ), tiles( "https://{s}.example.org/{z}/{x}/{y}.png" ) );
        assertEquals( List.of( "https://tile-a.example.org", "https://tile-b.example.org", "https://tile-c.example.org" ),
                tiles( "https://tile-{s}.example.org/{z}/{x}/{y}.png" ) );
        assertEquals( List.of( "https://tiles.a.example.org", "https://tiles.b.example.org", "https://tiles.c.example.org" ),
                tiles( "https://tiles.{s}.example.org/{z}/{x}/{y}.png" ) );
        // any other placeholder in the host cannot be a source
        assertEquals( List.of( ), tiles( "https://{z}.example.org/{x}/{y}.png" ) );
        assertEquals( List.of( ), tiles( "https://{a-c}.example.org/{z}/{x}/{y}.png" ) );
        for ( String strSource : tiles( "https://tile-{s}.example.org/{z}/{x}/{y}.png" ) )
        {
            assertNull( ContentSecurityPolicyMerger.validate( IMG, strSource ), strSource );
        }
    }

    /** An invalid URL or a URL without host: no source for its directive (the other one stays) and a WARN, never an ERROR */
    @Test
    public void testInvalidOrHostlessUrl( )
    {
        for ( String strUrl : new String [ ] {
                null, "", "   ", "tiles/{z}/{x}/{y}.png", "/tiles/{z}/{x}/{y}.png", "https:///tiles/{z}/{x}/{y}.png", "https://:8443/tiles",
                "https://tiles example.org/{z}", "https://tiles;example.org/{z}", "mailto:tiles@example.org"
        } )
        {
            assertEquals( List.of( ), tiles( strUrl ), String.valueOf( strUrl ) );
        }

        CapturingAppender appender = CapturingAppender.attach( );
        try
        {
            Map<String, List<String>> mapSources = sources( "tiles/{z}/{x}/{y}.png", OpenStreetMapProvider.DEFAULT_GEOCODER_URL );
            assertEquals( Map.of( CONNECT, List.of( NOMINATIM ) ), mapSources );
            assertEquals( 1, appender._listEvents.size( ), appender._listEvents.toString( ) );
            LogEvent event = appender._listEvents.get( 0 );
            assertEquals( Level.WARN, event.getLevel( ) );
            String strMessage = event.getMessage( ).getFormattedMessage( );
            assertTrue( strMessage.contains( IMG ) && strMessage.contains( OpenStreetMapProvider.PROPERTY_TILES_URL ), strMessage );

            appender._listEvents.clear( );
            assertEquals( Map.of( ), sources( "https:///tiles", "" ) );
            assertEquals( 2, appender._listEvents.size( ), appender._listEvents.toString( ) );
            assertTrue( appender._listEvents.stream( ).allMatch( e -> e.getLevel( ) == Level.WARN ), appender._listEvents.toString( ) );
        }
        finally
        {
            appender.detach( );
        }
    }

    /** The core uses the sources only while the plugin of this name is enabled: it is the name of the module in its plugin.xml */
    @Test
    public void testPluginName( ) throws IOException
    {
        Matcher matcher = Pattern.compile( "<name>([^<]+)</name>" ).matcher( Files.readString( PLUGIN_XML, StandardCharsets.UTF_8 ) );
        assertTrue( matcher.find( ) );
        assertEquals( matcher.group( 1 ).trim( ), new OpenStreetMapContentSecurityPolicySourceProvider( null, null ).getPluginName( ) );
    }

    /** The core accepts the sources (default and custom) and adds them to a policy that lacks them, once */
    @Test
    public void testSourcesAcceptedAndMergedByTheCore( )
    {
        for ( Map<String, List<String>> mapSources : List.of(
                sources( OpenStreetMapProvider.DEFAULT_TILES_URL, OpenStreetMapProvider.DEFAULT_GEOCODER_URL ),
                sources( "https://tile-{s}.example.org:8443/osm/{z}/{x}/{y}.png", "https://geo.example.org/nominatim" ) ) )
        {
            List<ContentSecurityPolicySource> listSources = coreSources( mapSources );
            String strPolicy = "default-src 'self'; img-src 'self' data:; connect-src 'self'; object-src 'none'";
            String strMerged = ContentSecurityPolicyMerger.merge( strPolicy, listSources ).getPolicy( );
            for ( ContentSecurityPolicySource source : listSources )
            {
                assertTrue( values( strMerged, source.getDirective( ) ).contains( source.getSource( ) ), strMerged );
            }
            assertEquals( strMerged, ContentSecurityPolicyMerger.merge( strMerged, listSources ).getPolicy( ), "merged twice" );
            assertFalse( strMerged.contains( "{" ), strMerged );
        }
    }

    /**
     * The hosts written in the stored value by the Liquibase scripts (LUT-36150) and the default sources of the module are not duplicated
     * by the core: same string, or same host in another case
     */
    @Test
    public void testStoredHostsNotDuplicated( )
    {
        List<ContentSecurityPolicySource> listSources = coreSources(
                sources( OpenStreetMapProvider.DEFAULT_TILES_URL, OpenStreetMapProvider.DEFAULT_GEOCODER_URL ) );

        assertEquals( STORED_POLICY, ContentSecurityPolicyMerger.merge( STORED_POLICY, listSources ).getPolicy( ) );

        String strUpperCase = STORED_POLICY.replace( TILES, "HTTPS://*.Tile.OpenStreetMap.org" ).replace( NOMINATIM, "https://NOMINATIM.openstreetmap.org" );
        assertEquals( strUpperCase, ContentSecurityPolicyMerger.merge( strUpperCase, listSources ).getPolicy( ) );

        // A site with another tile server: its host is added, the stored OpenStreetMap hosts stay (the module never removes a stored value)
        String strMerged = ContentSecurityPolicyMerger.merge( STORED_POLICY,
                coreSources( sources( "https://tiles.example.org/{z}/{x}/{y}.png", OpenStreetMapProvider.DEFAULT_GEOCODER_URL ) ) ).getPolicy( );
        assertEquals( List.of( TILES, "'self'", "data:", "https://tiles.example.org" ), values( strMerged, IMG ) );
        assertEquals( List.of( NOMINATIM, "'self'" ), values( strMerged, CONNECT ) );

        // A stored host with a trailing slash (edited by hand) stays allowed (the path / matches every path)
        String strSlash = STORED_POLICY.replace( NOMINATIM, NOMINATIM + "/" );
        List<String> listConnect = values( ContentSecurityPolicyMerger.merge( strSlash, listSources ).getPolicy( ), CONNECT );
        assertTrue( listConnect.contains( NOMINATIM + "/" ), listConnect.toString( ) );
    }

    /**
     * Captures the events of the application logger of Lutece
     */
    private static final class CapturingAppender extends AbstractAppender
    {
        private final List<LogEvent> _listEvents = new ArrayList<>( );
        private Logger _logger;
        private Level _previousLevel;

        private CapturingAppender( )
        {
            super( "osm-csp-test", null, null, true, Property.EMPTY_ARRAY );
        }

        static CapturingAppender attach( )
        {
            CapturingAppender appender = new CapturingAppender( );
            appender.start( );
            appender._logger = (Logger) LogManager.getLogger( AppLogService.getLogger( ).getName( ) );
            appender._previousLevel = appender._logger.getLevel( );
            appender._logger.addAppender( appender );
            appender._logger.setLevel( Level.WARN );
            return appender;
        }

        void detach( )
        {
            _logger.removeAppender( this );
            _logger.setLevel( _previousLevel );
            stop( );
        }

        @Override
        public void append( LogEvent event )
        {
            _listEvents.add( event.toImmutable( ) );
        }
    }
}
