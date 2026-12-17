/*
 * Copyright (c) 2002-2017, Mairie de Paris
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

import fr.paris.lutece.plugins.genericattributes.business.IMapProvider;
import fr.paris.lutece.portal.service.util.AppPropertiesService;
import fr.paris.lutece.util.ReferenceItem;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * OpenStreetMapProvider : provides Open street map support for Generic Attributes
 */
@ApplicationScoped
public class OpenStreetMapProvider implements IMapProvider
{
    private static final long serialVersionUID = 1L;
    private static final String PROPERTY_KEY = "genericattributes-openstreetmap.key";
    private static final String PROPERTY_DISPLAYED_NAME = "genericattributes-openstreetmap.displayName";
    private static final String TEMPLATE_HTML = "/admin/plugins/genericattributes/modules/openstreetmap/OpenStreetMapTemplate.html";

    /** Property of the URL template of the tile server (Leaflet syntax: {s} subdomain, {z}/{x}/{y} tile) */
    public static final String PROPERTY_TILES_URL = "genericattributes-openstreetmap.tiles.url";
    /** Property of the base URL of the Nominatim geocoding service (the map calls &lt;url&gt;/reverse) */
    public static final String PROPERTY_GEOCODER_URL = "genericattributes-openstreetmap.geocoder.url";
    /** Default tile server: the OpenStreetMap tiles */
    public static final String DEFAULT_TILES_URL = "https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png";
    /** Default geocoding service: the Nominatim service of OpenStreetMap */
    public static final String DEFAULT_GEOCODER_URL = "https://nominatim.openstreetmap.org";

    @Inject
    @ConfigProperty( name = PROPERTY_TILES_URL, defaultValue = DEFAULT_TILES_URL )
    private String _strTilesUrl;

    @Inject
    @ConfigProperty( name = PROPERTY_GEOCODER_URL, defaultValue = DEFAULT_GEOCODER_URL )
    private String _strGeocoderUrl;

    /**
     * {@inheritDoc}
     */
    @Override
    public String getKey( )
    {
        return AppPropertiesService.getProperty( PROPERTY_KEY );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDisplayedName( )
    {
        return AppPropertiesService.getProperty( PROPERTY_DISPLAYED_NAME );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getHtmlCode( )
    {
        return TEMPLATE_HTML;
    }

    /**
     * Returns the URL template of the tile server, given to the map by the template
     *
     * @return the URL template of the tiles
     */
    public String getTilesUrl( )
    {
        return _strTilesUrl;
    }

    /**
     * Returns the base URL of the geocoding service, given to the map by the template
     *
     * @return the base URL of the Nominatim service
     */
    public String getGeocoderUrl( )
    {
        return _strGeocoderUrl;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ReferenceItem toRefItem( )
    {
        ReferenceItem refItem = new ReferenceItem( );

        refItem.setCode( getKey( ) );
        refItem.setName( getDisplayedName( ) );

        return refItem;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString( )
    {
        return "Open Street Map Provider";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getParameter( int nKey )
    {
        return null;
    }
}
