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

The Liquibase script `init_core_genericattributes-openstreetmap.sql` (LUT-34298) completes, at the installation of the module, the Content-Security-Policy headers of type `page` : it adds `https://*.tile.openstreetmap.org` to `img-src` (tiles) and `https://nominatim.openstreetmap.org` to `connect-src` (geocoding). Nothing else is needed for the map.

 
* The script runs once, and not at all if a Content-Security-Policy of type `page` already contains `tile.openstreetmap.org` . A value without `img-src` or `connect-src` directive is not changed.
* If the policy is changed afterwards, or if an exception of the Content-Security-Policy header covers a page that displays a map (the value of an exception replaces the whole value of the header), keep these two hosts in it.
* Do not add values such as `*` , `'unsafe-eval'` or `frame-src *` : the scripts and styles of the module are served by the site itself.

 **Cross-Origin-Embedder-Policy** 

The default value of the core is `require-corp` . The tiles are requested without the `crossOrigin` option of Leaflet, and the OpenStreetMap tile servers send no `Cross-Origin-Resource-Policy` header: the browser blocks them and the map stays grey (LUT-32467, fix expected in `genericattributes_openstreetmap.js` ). The requests to Nominatim are not affected. Until the fix, keep the global value of the header and create an exception for this header restricted to the pages that display a map, with the value `credentialless` , for instance with the URL pattern `/jsp/site/Portal.jsp?page=forms*` for the forms of the front office: the tiles are then loaded without cookies, and the page stays cross-origin isolated. Do not use `unsafe-none` .

A pattern of exception (Ant style) is compared to the URL with its query string, and to each parameter of the query alone.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-genericattributes-openstreetmap/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*