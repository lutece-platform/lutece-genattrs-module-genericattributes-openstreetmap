![](https://dev.lutece.paris.fr/jenkins/buildStatus/icon?job=genattrs-module-genericattributes-openstreetmap-deploy)
[![Alerte](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap&metric=alert_status)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap)
[![Line of code](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap&metric=ncloc)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap)
[![Coverage](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap&metric=coverage)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap)

# Module genericattributes openstreetmap

## Introduction

This module adds the map provider **OpenStreet Map** to the geolocation questions of `plugin-genericattributes` , used by `plugin-forms` and `plugin-appointment` . The question then displays a Leaflet map (Leaflet 1.9.4 is shipped with the module) with the OpenStreetMap tiles:

 
* a click on the map places the marker, fills the coordinates of the question (X, Y) and looks for the address of the point with the reverse geocoding of Nominatim; the address found fills the address field of the question, and the OpenStreetMap id and type of the place fill its `idAddress` and `geometry` fields; when no address is found, the address already entered is kept and a message is displayed;
* the button **Show on the map** places the marker at the coordinates of the question;
* in read only mode, the map shows the marker of the answer.

Without coordinates, the map is centred on Paris. The tile server ( `https://{s}.tile.openstreetmap.org` ) and the geocoding server ( `https://nominatim.openstreetmap.org` ) are fixed in `genericattributes_openstreetmap.js` : no property changes them, and the site must respect the usage policies of these public OpenStreetMap services.

## Dependencies

 
*  `lutece-core` 8.1 or later;
*  `plugin-genericattributes` 3.2 or later.

## Installation

The module is part of `forms-starter` : a site built on this starter has nothing to add. Otherwise add the dependency to the `pom.xml` of the site; its version is managed by the Lutece BOM ( `lutece-bom` ).


```

<dependency>
    <groupId>fr.paris.lutece.plugins</groupId>
    <artifactId>module-genericattributes-openstreetmap</artifactId>
    <type>lutece-plugin</type>
</dependency>
                    
```


Enable the plugin `genericattributes-openstreetmap` in **Plugins Management** . In the back office of `plugin-forms` , choose **OpenStreet Map** in the **Map** field of a geolocation question.

## Configuration

Properties read by the module, defined in `WEB-INF/conf/plugins/form-openstreetmap.properties` and overridable in `WEB-INF/conf/override/plugins/` :

| Property| Value in the file| Use|
|-----------------|-----------------|-----------------|
|  `genericattributes-openstreetmap.key` |  `openstreetmap` | Key of the provider, stored with each geolocation question that uses it. Do not change it once questions use the provider: they would no longer find it, and the templates of `plugin-forms` test the value `openstreetmap` .|
|  `genericattributes-openstreetmap.displayName` |  `OpenStreet Map` | Name of the provider in the list of map providers of a geolocation question.|

The code has no default value for these two properties: keep them defined.

## Security headers

Lutece 8 serves the pages with the security headers managed in **Security header Management** .

 **Content-Security-Policy** 

The Liquibase script `init_core_genericattributes-openstreetmap.sql` (LUT-34298, LUT-32467) completes, at the installation of the module, each Content-Security-Policy header of type `page` and its custom values defined for URL patterns: it adds `https://*.tile.openstreetmap.org` to `img-src` (tiles) and `https://nominatim.openstreetmap.org` to `connect-src` (geocoding). A site that installed the module in 2.0.x gets the same changes from the upgrade script `update_core_genericattributes-openstreetmap-2.0.0-2.1.0.sql` . Nothing else is needed for the map.

 
* A value that already holds a source is not changed. A value without `img-src` or `connect-src` directive (custom policy with `default-src` alone, for instance), or that would exceed 1024 characters with the source, is not changed either: the startup log then shows a warning (precondition failed on a changeset of the module), and the two sources must be added by hand in the **Security header Management** screen of the core.
* If the policy is changed afterwards, or if an exception of the Content-Security-Policy header covers a page that displays a map (the value of an exception replaces the whole value of the header), keep these two hosts in it.
* Do not add values such as `*` , `'unsafe-eval'` or `frame-src *` : the scripts and styles of the module are served by the site itself.

 **Cross-Origin-Embedder-Policy** 

The default value of the core, `require-corp` , needs nothing for the map: the tile layer is loaded in CORS mode ( `crossOrigin` option of Leaflet) and the OpenStreetMap tile servers send the CORS headers ( `Access-Control-Allow-Origin` ). The requests to Nominatim are CORS requests too. Do not create an exception of this header for the pages that display a map. If the tile server is replaced, the new tile server must send the CORS headers ( `Access-Control-Allow-Origin` ).

 **Other headers** 

The security headers of the pages (Content-Security-Policy, Cross-Origin-Embedder-Policy and the others) are managed only by the security headers feature of the core ( **Security header Management** ): the module sets no header itself, and adds what it needs to these headers with its Liquibase init script.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-genericattributes-openstreetmap/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*