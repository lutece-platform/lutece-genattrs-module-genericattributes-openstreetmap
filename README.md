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

Without coordinates, the map is centred on Paris. The tile server ( `https://{s}.tile.openstreetmap.org` by default) and the geocoding server ( `https://nominatim.openstreetmap.org` by default) are set by the properties below; the site must respect the usage policies of the public OpenStreetMap services it uses.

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
|  `genericattributes-openstreetmap.tiles.url` |  `https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png` | URL template of the tile server, in the syntax of Leaflet ( `{s}` subdomain, `{z}/{x}/{y}` tile). Its scheme, host and port (never its path) are declared to the Content-Security-Policy ( `img-src` , see below).|
|  `genericattributes-openstreetmap.geocoder.url` |  `https://nominatim.openstreetmap.org` | Base URL of the Nominatim reverse geocoding service: the map calls `<url>/reverse` . Its scheme, host and port (never its path) are declared to the Content-Security-Policy ( `connect-src` , see below).|

The code has no default value for the first two properties: keep them defined. The last two default to the OpenStreetMap services.

## Security headers

Lutece 8 serves the pages with the security headers managed in **Security header Management** .

 **Content-Security-Policy** 

The module declares to the core the sources the map needs (extension point `IContentSecurityPolicySourceProvider` of lutece-core 8.1, LUT-36145): the scheme, host and port (never the path) of `genericattributes-openstreetmap.tiles.url` in `img-src` ( `https://*.tile.openstreetmap.org` by default: the placeholder `{s}` becomes `*` when it is the whole first label of the host, and gives the hosts of the Leaflet subdomains `a` , `b` and `c` when it is part of a label, as in `https://tile-{s}.example.org` ) and those of `genericattributes-openstreetmap.geocoder.url` in `connect-src` ( `https://nominatim.openstreetmap.org` by default). While the plugin `genericattributes-openstreetmap` is enabled, the core adds them at run time to the Content-Security-Policy and Content-Security-Policy-Report-Only headers and to their custom values by URL pattern, without changing the values stored by the administrator. The **Security header Management** screen lists them in the section of the sources declared by the modules, where the administrator can refuse them, or allow them again. Nothing else is needed for the map, also when a policy or an exception is changed or created afterwards, and when another tile server or geocoding service is configured. A URL from which no valid source can be derived (no host, invalid port, placeholder other than `{s}` in the host) declares nothing for its directive and logs a warning at startup: the policy stays valid, and the source must then be added by hand.

In addition, the Liquibase scripts `init_core_genericattributes-openstreetmap.sql` (installation) and `update_core_genericattributes-openstreetmap-2.1.0-2.1.1.sql` (sites installed in 2.0.x or 2.1.0) write the default OpenStreetMap hosts into the stored values of the Content-Security-Policy headers of type `page` and into their custom values (LUT-34298, LUT-32467, LUT-36150). They were written before the core could take the sources of the modules, and are kept so that the sites already installed and the new ones end with the same values.

 
* The hosts written by these scripts belong to the stored values: refusing the sources of the module does not remove them. To block the OpenStreetMap servers, refuse the sources of the module and also remove these hosts from the values in **Security header Management** . A site that configures another tile server or geocoding service keeps these default OpenStreetMap hosts in its stored values, in addition to the hosts of its own servers declared by the module: they are not needed any more, and only an edit of the stored values (headers and custom values) in **Security header Management** removes them.
* A value that the scripts could not complete (no `img-src` or `connect-src` directive, or more than 1024 characters) shows a warning in the startup log; the sources declared by the module cover it, unless they are refused or the directive is `'none'` .
* Do not add values such as `*` , `'unsafe-eval'` or `frame-src *` : the scripts and styles of the module are served by the site itself.

 **Cross-Origin-Embedder-Policy** 

The default value of the core, `require-corp` , needs nothing for the map: the tile layer is loaded in CORS mode ( `crossOrigin` option of Leaflet) and the OpenStreetMap tile servers send the CORS headers ( `Access-Control-Allow-Origin` ). The requests to Nominatim are CORS requests too. Do not create an exception of this header for the pages that display a map. If the tile server is replaced, the new tile server must send the CORS headers ( `Access-Control-Allow-Origin` ).

 **Other headers** 

The security headers of the pages (Content-Security-Policy, Cross-Origin-Embedder-Policy and the others) are managed only by the security headers feature of the core ( **Security header Management** ): the module sets no header itself, and declares to the core the sources it needs.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-genericattributes-openstreetmap/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*