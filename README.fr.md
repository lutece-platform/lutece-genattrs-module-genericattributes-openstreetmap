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

Sans coordonnées, la carte est centrée sur Paris. Le serveur de tuiles ( `https://{s}.tile.openstreetmap.org` par défaut) et le serveur de géocodage ( `https://nominatim.openstreetmap.org` par défaut) sont définis par les propriétés ci-dessous ; le site doit respecter les conditions d'utilisation des services publics d'OpenStreetMap qu'il utilise.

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
|  `genericattributes-openstreetmap.tiles.url` |  `https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png` | Modèle d'URL du serveur de tuiles, dans la syntaxe de Leaflet (sous-domaine `{s}` , tuile `{z}/{x}/{y}` ). Son schéma, son hôte et son port (jamais son chemin) sont déclarés à la Content-Security-Policy ( `img-src` , voir plus bas).|
|  `genericattributes-openstreetmap.geocoder.url` |  `https://nominatim.openstreetmap.org` | URL de base du service de géocodage inverse Nominatim : la carte appelle `<url>/reverse` . Son schéma, son hôte et son port (jamais son chemin) sont déclarés à la Content-Security-Policy ( `connect-src` , voir plus bas).|

Le code n'a pas de valeur par défaut pour les deux premières propriétés : les garder définies. Les deux dernières valent par défaut les services d'OpenStreetMap.

## En-têtes de sécurité

Lutece 8 sert les pages avec les en-têtes de sécurité gérés dans **Gestion des en-têtes de sécurité** .

 **Content-Security-Policy** 

Le module déclare au core les sources dont la carte a besoin (point d'extension `IContentSecurityPolicySourceProvider` de lutece-core 8.1, LUT-36145) : le schéma, l'hôte et le port (jamais le chemin) de `genericattributes-openstreetmap.tiles.url` dans `img-src` ( `https://*.tile.openstreetmap.org` par défaut : le paramètre `{s}` devient `*` quand il forme tout le premier label de l'hôte, et donne les hôtes des sous-domaines `a` , `b` et `c` de Leaflet quand il fait partie d'un label, comme dans `https://tile-{s}.example.org` ) et ceux de `genericattributes-openstreetmap.geocoder.url` dans `connect-src` ( `https://nominatim.openstreetmap.org` par défaut). Tant que le plugin `genericattributes-openstreetmap` est activé, le core les ajoute à l'exécution aux en-têtes Content-Security-Policy et Content-Security-Policy-Report-Only et à leurs valeurs personnalisées par motif d'URL, sans changer les valeurs enregistrées par l'administrateur. L'écran **Gestion des en-têtes de sécurité** les liste dans la section des sources déclarées par les modules, où l'administrateur peut les refuser, ou les autoriser à nouveau. La carte n'a besoin de rien d'autre, y compris quand une politique ou une exception est modifiée ou créée ensuite, et quand un autre serveur de tuiles ou de géocodage est configuré. Une URL dont aucune source valide ne peut être tirée (sans hôte, port invalide, paramètre autre que `{s}` dans l'hôte) ne déclare rien pour sa directive et affiche un avertissement au démarrage : la politique reste valide, et la source doit alors être ajoutée à la main.

En outre, les scripts Liquibase `init_core_genericattributes-openstreetmap.sql` (installation) et `update_core_genericattributes-openstreetmap-2.1.0-2.1.1.sql` (sites installés en 2.0.x ou 2.1.0) écrivent les hôtes OpenStreetMap par défaut dans les valeurs enregistrées des en-têtes Content-Security-Policy de type `page` et dans leurs valeurs personnalisées (LUT-34298, LUT-32467, LUT-36150). Ils datent d'avant la prise en compte des sources des modules par le core, et sont gardés pour que les sites déjà installés et les nouveaux finissent avec les mêmes valeurs.

 
* Les hôtes écrits par ces scripts font partie des valeurs enregistrées : refuser les sources du module ne les retire pas. Pour bloquer les serveurs d'OpenStreetMap, refuser les sources du module et retirer aussi ces hôtes des valeurs dans **Gestion des en-têtes de sécurité** . Un site qui configure un autre serveur de tuiles ou de géocodage garde ces hôtes OpenStreetMap par défaut dans ses valeurs enregistrées, en plus des hôtes de ses propres serveurs déclarés par le module : ils ne servent plus, et seule une modification des valeurs enregistrées (en-têtes et valeurs personnalisées) dans **Gestion des en-têtes de sécurité** les retire.
* Une valeur que les scripts n'ont pas pu compléter (sans directive `img-src` ou `connect-src` , ou de plus de 1024 caractères) affiche un avertissement dans le journal de démarrage ; les sources déclarées par le module la couvrent, sauf si elles sont refusées ou si la directive vaut `'none'` .
* Ne pas ajouter de valeurs comme `*` , `'unsafe-eval'` ou `frame-src *` : les scripts et les styles du module sont servis par le site lui-même.

 **Cross-Origin-Embedder-Policy** 

La valeur par défaut du core, `require-corp` , ne demande rien pour la carte : la couche de tuiles est chargée en mode CORS (option `crossOrigin` de Leaflet) et les serveurs de tuiles OpenStreetMap envoient les en-têtes CORS ( `Access-Control-Allow-Origin` ). Les requêtes vers Nominatim sont elles aussi des requêtes CORS. Ne pas créer d'exception de cet en-tête pour les pages qui affichent une carte. Si le serveur de tuiles est remplacé, le serveur de tuiles doit envoyer les en-têtes CORS ( `Access-Control-Allow-Origin` ).

 **Autres en-têtes** 

Les en-têtes de sécurité des pages (Content-Security-Policy, Cross-Origin-Embedder-Policy et les autres) sont gérés uniquement par la fonctionnalité d'en-têtes de sécurité du core ( **Gestion des en-têtes de sécurité** ) : le module ne pose aucun en-tête lui-même et déclare au core les sources dont il a besoin.


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/module-genericattributes-openstreetmap/)



 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*