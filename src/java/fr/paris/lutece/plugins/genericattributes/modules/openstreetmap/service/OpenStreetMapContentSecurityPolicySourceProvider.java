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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import fr.paris.lutece.portal.service.securityheader.ContentSecurityPolicyMerger;
import fr.paris.lutece.portal.service.securityheader.IContentSecurityPolicySourceProvider;
import fr.paris.lutece.portal.service.util.AppLogService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Declares to the core the Content-Security-Policy sources the OpenStreetMap map needs: the tile server (<code>img-src</code>) and the
 * Nominatim geocoding service (<code>connect-src</code>). The sources are the scheme, the host and the port of the URLs configured by
 * {@link OpenStreetMapProvider#PROPERTY_TILES_URL} and {@link OpenStreetMapProvider#PROPERTY_GEOCODER_URL}, the ones the map uses, never
 * their path. The core adds them to the Content-Security-Policy headers while the module is enabled, unless the administrator refused them
 * in the security headers screen. A URL from which no valid source can be derived declares nothing for its directive and logs a warning, so
 * that the policy is never broken.
 */
@ApplicationScoped
public class OpenStreetMapContentSecurityPolicySourceProvider implements IContentSecurityPolicySourceProvider
{
    /** Directive of the tiles */
    public static final String DIRECTIVE_TILES = "img-src";
    /** Directive of the geocoding requests (fetch) */
    public static final String DIRECTIVE_GEOCODER = "connect-src";

    // The subdomains Leaflet puts in place of {s}: its default (option subdomains = 'abc'), the map does not set this option
    static final List<String> LEAFLET_SUBDOMAINS = List.of( "a", "b", "c" );

    private static final String PLACEHOLDER_SUBDOMAIN = "{s}";
    private static final int MAX_PORT = 65535;
    // [scheme:]//[userinfo@]authority, then the path, the query or the fragment (a scheme-relative URL keeps the scheme of the page)
    private static final Pattern PATTERN_AUTHORITY = Pattern.compile( "^(?:([a-z][a-z0-9+.-]*):)?//(?:[^/?#@]*@)?([^/?#]*)", Pattern.CASE_INSENSITIVE );
    // host[:port]
    private static final Pattern PATTERN_PORT = Pattern.compile( ":([0-9]+)$" );

    private String _strTilesUrl;
    private String _strGeocoderUrl;

    /**
     * Constructor for the CDI proxy
     */
    protected OpenStreetMapContentSecurityPolicySourceProvider( )
    {
    }

    /**
     * Constructor
     *
     * @param strTilesUrl
     *            the URL template of the tile server
     * @param strGeocoderUrl
     *            the base URL of the geocoding service
     */
    @Inject
    public OpenStreetMapContentSecurityPolicySourceProvider(
            @ConfigProperty( name = OpenStreetMapProvider.PROPERTY_TILES_URL, defaultValue = OpenStreetMapProvider.DEFAULT_TILES_URL ) String strTilesUrl,
            @ConfigProperty( name = OpenStreetMapProvider.PROPERTY_GEOCODER_URL, defaultValue = OpenStreetMapProvider.DEFAULT_GEOCODER_URL ) String strGeocoderUrl )
    {
        _strTilesUrl = strTilesUrl;
        _strGeocoderUrl = strGeocoderUrl;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getPluginName( )
    {
        return GenericAttributesOpenStreetMapPlugin.PLUGIN_NAME;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, List<String>> getSources( )
    {
        Map<String, List<String>> mapSources = new LinkedHashMap<>( );
        addSources( mapSources, DIRECTIVE_TILES, OpenStreetMapProvider.PROPERTY_TILES_URL, _strTilesUrl );
        addSources( mapSources, DIRECTIVE_GEOCODER, OpenStreetMapProvider.PROPERTY_GEOCODER_URL, _strGeocoderUrl );
        return mapSources;
    }

    /**
     * Adds the sources of a configured URL to a directive, or logs a warning when the URL gives none
     *
     * @param mapSources
     *            the sources by directive
     * @param strDirective
     *            the directive
     * @param strProperty
     *            the property of the URL
     * @param strUrl
     *            the configured URL
     */
    private static void addSources( Map<String, List<String>> mapSources, String strDirective, String strProperty, String strUrl )
    {
        List<String> listSources = toSources( strDirective, strUrl );
        if ( listSources.isEmpty( ) )
        {
            AppLogService.getLogger( ).warn(
                    "OpenStreetMap: no Content-Security-Policy {} source declared, the URL '{}' of the property {} has no valid scheme://host[:port]: add the source by hand in the security headers screen if the map needs it",
                    strDirective, strUrl, strProperty );
        }
        else
        {
            mapSources.put( strDirective, listSources );
        }
    }

    /**
     * Derives the host sources of a URL for a directive: its scheme, its host and its port, without the user information, the path, the
     * query and the fragment, in lower case. The Leaflet placeholder {s} of the subdomain becomes the wildcard <code>*</code> when it is the
     * whole first label of the host (<code>https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png</code> gives
     * <code>https://*.tile.openstreetmap.org</code>), and the list of the subdomains Leaflet uses (a, b, c) when it is part of a label
     * (<code>https://tile-{s}.example.org</code>). Each source must be accepted by the core.
     *
     * @param strDirective
     *            the directive
     * @param strUrl
     *            the URL
     * @return the sources, empty when the URL has no valid scheme and host (no host, other placeholder in the host, invalid port, source
     *         refused by the core)
     */
    static List<String> toSources( String strDirective, String strUrl )
    {
        if ( strUrl == null )
        {
            return List.of( );
        }
        Matcher matcher = PATTERN_AUTHORITY.matcher( strUrl.trim( ) );
        if ( !matcher.find( ) )
        {
            return List.of( );
        }
        String strScheme = matcher.group( 1 );
        String strAuthority = matcher.group( 2 ).toLowerCase( Locale.ROOT );
        Matcher port = PATTERN_PORT.matcher( strAuthority );
        if ( port.find( ) && ( port.group( 1 ).length( ) > 5 || Integer.parseInt( port.group( 1 ) ) > MAX_PORT ) )
        {
            return List.of( );
        }
        String strPrefix = ( strScheme == null ) ? "" : strScheme.toLowerCase( Locale.ROOT ) + "://";

        List<String> listAuthorities = new ArrayList<>( );
        if ( strAuthority.startsWith( PLACEHOLDER_SUBDOMAIN + "." ) )
        {
            listAuthorities.add( "*" + strAuthority.substring( PLACEHOLDER_SUBDOMAIN.length( ) ) );
        }
        else if ( strAuthority.contains( PLACEHOLDER_SUBDOMAIN ) )
        {
            LEAFLET_SUBDOMAINS.forEach( strSubdomain -> listAuthorities.add( strAuthority.replace( PLACEHOLDER_SUBDOMAIN, strSubdomain ) ) );
        }
        else
        {
            listAuthorities.add( strAuthority );
        }

        List<String> listSources = new ArrayList<>( );
        for ( String strHost : listAuthorities )
        {
            String strSource = strPrefix + strHost;
            if ( ContentSecurityPolicyMerger.validate( strDirective, strSource ) != null )
            {
                return List.of( );
            }
            listSources.add( strSource );
        }
        return listSources;
    }
}
