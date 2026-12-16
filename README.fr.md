![](https://dev.lutece.paris.fr/jenkins/buildStatus/icon?job=genattrs-module-genericattributes-openstreetmap-deploy)
[![Alerte](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap&metric=alert_status)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap)
[![Line of code](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap&metric=ncloc)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap)
[![Coverage](https://dev.lutece.paris.fr/sonar/api/project_badges/measure?project=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap&metric=coverage)](https://dev.lutece.paris.fr/sonar/dashboard?id=fr.paris.lutece.plugins%3Amodule-genericattributes-openstreetmap)

# Module genericattributes openstreetmap

## Introduction

Ce module ajoute le fournisseur de carte **OpenStreet Map** aux questions de géolocalisation du `plugin-genericattributes` , utilisées par le `plugin-forms` et le `plugin-appointment` . La question affiche alors une carte Leaflet (Leaflet 1.9.4 est fourni avec le module) avec les tuiles OpenStreetMap :

 
* un clic sur la carte place le marqueur, remplit les coordonnées de la question (X, Y) et cherche l'adresse du point par le géocodage inverse de Nominatim ; l'adresse trouvée remplit le champ adresse de la question, et l'identifiant et le type OpenStreetMap du lieu remplissent ses champs `idAddress` et `geometry` ; si aucune adresse n'est trouvée, l'adresse déjà saisie est gardée et un message est affiché ;
* le bouton **Afficher sur la carte** place le marqueur aux coordonnées de la question ;
* en lecture seule, la carte affiche le marqueur de la réponse.

Sans coordonnées, la carte est centrée sur Paris. Le serveur de tuiles ( `https://{s}.tile.openstreetmap.org` ) et le serveur de géocodage ( `https://nominatim.openstreetmap.org` ) sont fixés dans `genericattributes_openstreetmap.js` : aucune propriété ne les change, et le site doit respecter les conditions d'utilisation de ces services publics d'OpenStreetMap.

## Dépendances

 
*  `lutece-core` 8.1 ou plus ;
*  `plugin-genericattributes` 3.2 ou plus.

## Installation

Le module fait partie du `forms-starter` : un site construit sur ce starter n'a rien à ajouter. Sinon, ajouter la dépendance au `pom.xml` du site ; sa version est gérée par le BOM Lutece ( `lutece-bom` ).


```

<dependency>
    <groupId>fr.paris.lutece.plugins</groupId>
    <artifactId>module-genericattributes-openstreetmap</artifactId>
    <type>lutece-plugin</type>
</dependency>
                    
```


Activer le plugin `genericattributes-openstreetmap` dans **Gestion des Plugins** . Dans le back office du `plugin-forms` , choisir **OpenStreet Map** dans le champ **Carte** d'une question de géolocalisation.

## Configuration

Propriétés lues par le module, définies dans `WEB-INF/conf/plugins/form-openstreetmap.properties` et surchargeables dans `WEB-INF/conf/override/plugins/` :

| Propriété| Valeur dans le fichier| Rôle|
|-----------------|-----------------|-----------------|
|  `genericattributes-openstreetmap.key` |  `openstreetmap` | Clé du fournisseur, enregistrée avec chaque question de géolocalisation qui l'utilise. Ne pas la changer une fois que des questions utilisent le fournisseur : elles ne le retrouveraient plus, et les templates du `plugin-forms` testent la valeur `openstreetmap` .|
|  `genericattributes-openstreetmap.displayName` |  `OpenStreet Map` | Nom du fournisseur dans la liste des fournisseurs de carte d'une question de géolocalisation.|

Le code n'a pas de valeur par défaut pour ces deux propriétés : les garder définies.

## En-têtes de sécurité

Lutece 8 sert les pages avec les en-têtes de sécurité gérés dans **Gestion des en-têtes de sécurité** .

 **Content-Security-Policy** 

Le script Liquibase `init_core_genericattributes-openstreetmap.sql` (LUT-34298, LUT-32467) complète, à l'installation du module, chaque en-tête Content-Security-Policy de type `page` et ses valeurs personnalisées par motif d'URL : il ajoute `https://*.tile.openstreetmap.org` à `img-src` (tuiles) et `https://nominatim.openstreetmap.org` à `connect-src` (géocodage). Un site qui a installé le module en 2.0.x reçoit les mêmes modifications du script de montée de version `update_core_genericattributes-openstreetmap-2.0.0-2.1.0.sql` . La carte n'a besoin de rien d'autre.

 
* Une valeur qui contient déjà une source n'est pas modifiée. Une valeur sans directive `img-src` ou `connect-src` (politique personnalisée avec `default-src` seul, par exemple), ou qui dépasserait 1024 caractères avec la source, n'est pas modifiée non plus : le journal de démarrage affiche alors un avertissement (précondition en échec sur un changeset du module), et il faut ajouter les deux sources à la main dans l'écran **Gestion des en-têtes de sécurité** du core.
* Si la politique est modifiée ensuite, ou si une exception de l'en-tête Content-Security-Policy couvre une page qui affiche une carte (la valeur d'une exception remplace toute la valeur de l'en-tête), y garder ces deux hôtes.
* Ne pas ajouter de valeurs comme `*` , `'unsafe-eval'` ou `frame-src *` : les scripts et les styles du module sont servis par le site lui-même.

 **Cross-Origin-Embedder-Policy** 

La valeur par défaut du core, `require-corp` , ne demande rien pour la carte : la couche de tuiles est chargée en mode CORS (option `crossOrigin` de Leaflet) et les serveurs de tuiles OpenStreetMap envoient les en-têtes CORS ( `Access-Control-Allow-Origin` ). Les requêtes vers Nominatim sont elles aussi des requêtes CORS. Ne pas créer d'exception de cet en-tête pour les pages qui affichent une carte. Si le serveur de tuiles est remplacé, le serveur de tuiles doit envoyer les en-têtes CORS ( `Access-Control-Allow-Origin` ).

 **Autres en-têtes** 

Les en-têtes de sécurité des pages (Content-Security-Policy, Cross-Origin-Embedder-Policy et les autres) sont gérés uniquement par la fonctionnalité d'en-têtes de sécurité du core ( **Gestion des en-têtes de sécurité** ) : le module ne pose aucun en-tête lui-même et ajoute ce dont il a besoin à ces en-têtes par son script Liquibase d'initialisation.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-genericattributes-openstreetmap/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*