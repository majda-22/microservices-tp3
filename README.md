# TP3 — Architecture événementielle et traitement de flux avec Kafka

**Réalisé par : Majda Ait Lamouden**  
**Filière : II-BDCC 3**  
**Module : Systèmes Distribués et DevOps**

## Objectif

Ce TP met en place une chaîne de traitement de visites de pages : publication d'événements, consommation, production périodique, agrégation par Kafka Streams et visualisation en temps réel. Les échanges avec Kafka sont d'abord vérifiés depuis des processus Java natifs, puis avec une infrastructure Docker.

## Environnement et architecture

Le code utilise Java 17, Spring Boot 3.3.5 et Spring Cloud 2023.0.3. La distribution Confluent 7.6.1 fournit Kafka et ZooKeeper. Les deux binders Spring Cloud Stream, `kafka` et `kstream`, sont configurés séparément.

```mermaid
flowchart LR
 REST[Producteur REST / StreamBridge] --> T2[(T2)]
 REST -->|analytics=true| T3[(T3)]
 Supplier[Supplier · 200 ms] --> T3
 T2 --> Consumer[Consumer]
 T3 --> Consumer
 T3 --> Filter[Durée supérieure à 100 ms]
 Filter --> Windows[Groupement par page / fenêtres fixes de 5 s]
 Windows --> Store[(count-store)]
 Windows --> T4[(T4)]
 Store --> Query[Interactive Queries]
 Query --> SSE[Flux SSE /analytics]
 SSE --> Browser[Tableau de bord Web]
```

## Première vérification : exécution native

La distribution Kafka est récupérée depuis l'image Confluent et ses bibliothèques sont extraites localement. Kafka et ZooKeeper sont ensuite exécutés par la **JVM de la machine hôte**. Aucun conteneur de broker n'est démarré pendant cette vérification. Le même téléchargement sert ainsi aux deux modes d'exécution.

```bash
bash scripts/start-native.sh
bash scripts/check-native.sh
bash scripts/stop-native.sh
```

ZooKeeper écoute sur `22181` et Kafka sur `29092`. Les clients console créent le topic `T1`, publient deux messages puis les relisent depuis le début. La sortie effective du consumer est conservée dans [verification/native-console.txt](verification/native-console.txt). Les configurations, PID et fichiers de données restent dans `.runtime/`, exclu du dépôt.

## Deuxième vérification : infrastructure Docker

Le fichier `compose.yml` lance ZooKeeper, un broker Kafka et Kafka UI. Deux listeners distinguent les échanges internes au réseau Docker de l'accès des clients exécutés sur l'hôte :

| Usage | Adresse annoncée |
|---|---|
| Application Spring et clients de l'hôte | `localhost:9092` |
| Kafka UI et clients du réseau Docker | `kafka:29092` |
| Console Web Kafka | http://localhost:9083 |
| Application et Swagger | http://localhost:8383 |

```bash
docker compose up -d --wait
bash scripts/check-docker.sh
```

Les deux messages de vérification sont envoyés et relus avec `kafka-console-producer` et `kafka-console-consumer` dans le conteneur. Leur sortie est conservée dans [verification/docker-console.txt](verification/docker-console.txt).

![Broker et topics observés dans Kafka UI](screenshots/01-kafka-topics.png)

Les facteurs de réplication sont fixés à un pour cette infrastructure locale à un seul broker. Cette configuration ne fournit pas de tolérance à la perte du broker.

## Événements, producteur REST et Consumer

Le contrat `PageEvent` contient `name`, `user`, `date` et `duration`. Le serveur calcule la date de l'événement à la réception d'une publication REST. Le nom et l'utilisateur doivent être renseignés, et la durée doit rester comprise entre zéro et 600 000 millisecondes.

```http
POST /api/events
Content-Type: application/json

{"name":"P1","user":"Majda","duration":250}
```

Cette publication utilise `StreamBridge` et le topic `T2`. Le paramètre `analytics=true` dirige la publication vers `T3` pour exercer aussi le traitement analytique. Le code HTTP 202 signale l'acceptation par la chaîne de publication ; il ne signifie pas que tous les traitements asynchrones sont déjà terminés.

![Publication réellement exécutée dans Swagger UI](screenshots/02-producer-swagger.png)

Le Consumer fonctionnel s'abonne à `T2` et `T3`. Il comptabilise les événements reçus et conserve les cent derniers pour la vérification, accessibles à `/api/consumed`. Cet historique borné évite une accumulation sans limite en mémoire.

![Événements effectivement reçus par le Consumer](screenshots/03-consumer.png)

## Production périodique et Kafka Streams

Le `Supplier<PageEvent>` produit automatiquement des visites de `P1` et `P2` avec une période configurée de 200 ms, avec des utilisateurs et des durées variables. Le binder Kafka publie ces messages sur `T3`.

La fonction analytique applique successivement un filtre `duration > 100`, un changement de clé vers le nom de page, puis un regroupement par clé. Le découpage temporel utilise l’horodatage des enregistrements Kafka ; le champ `date` fait partie du contenu métier. Le comptage utilise des fenêtres **fixes et non chevauchantes de cinq secondes**, sans période de grâce. Les événements arrivant après la fermeture de leur fenêtre ne sont donc pas réintégrés à cette fenêtre, conformément au [fonctionnement des fenêtres sans délai de grâce](https://kafka.apache.org/37/streams/upgrade-guide/).

Le store `count-store` utilise un stockage en mémoire avec une rétention de deux minutes. Son changelog Kafka permet la reconstruction de l'état après un redémarrage. Les résultats sont également publiés sur `T4`, avec une clé constituée du nom de page et du début de fenêtre. La fréquence de commit est réduite à une seconde pour rendre les mises à jour rapidement observables.

## Interactive Queries et SSE

L'endpoint `/api/analytics` interroge réellement le Window Store et retourne ses entrées sur les trente dernières secondes. La réponse indique explicitement si le store est prêt. Le flux `/analytics`, de type `text/event-stream`, pousse un instantané chaque seconde. Le mécanisme de lecture suit les [Interactive Queries documentées par Spring Cloud Stream](https://docs.spring.io/spring-cloud-stream/reference/kafka/kafka-streams-binder/interactive-queries.html).

Le navigateur utilise `EventSource` pour recevoir ces instantanés. Il affiche les valeurs de la dernière fenêtre de cinq secondes, les courbes `P1` et `P2`, puis le détail des fenêtres conservées. Les remises à zéro des courbes correspondent aux changements de fenêtre et non à une perte de messages.

![Tableau de bord mis à jour par les événements SSE](screenshots/04-live-analytics.png)

![Groupes de consommateurs et progression dans Kafka UI](screenshots/05-consumer-groups.png)

## Validation

Le test de topologie utilise `TopologyTestDriver` et le vrai traitement `PageAnalytics.aggregate`. Il vérifie que les visites trop courtes sont exclues, que les pages sont comptées séparément et que deux fenêtres successives ne mélangent pas leurs résultats.

Les contrôles en fonctionnement publient un événement REST unique et attendent sa réception par le Consumer. Ils envoient ensuite trois événements vers `T3` et attendent leur comptage dans le store. Un événement trop court permet de vérifier le filtre ; les événements `P1` et `P2` confirment l'activité du Supplier. Le contrôle lit aussi un véritable message SSE et vérifie le rejet des entrées invalides. Les résultats sont conservés dans `verification/`.

```bash
mvn clean verify
./start.sh
python3 verification/check.py
# Tableau de bord : http://localhost:8383
# Swagger : http://localhost:8383/swagger-ui/index.html
./stop.sh
```

## Bilan

Les composants échangent des événements à travers Kafka sans couplage direct entre le producteur et le traitement analytique. Spring Cloud Stream fournit les bindings fonctionnels, Kafka Streams maintient les agrégats temporels, et SSE rend ces résultats visibles dans le navigateur. La démonstration utilise un broker unique et une seule instance analytique : une mise en production demanderait une stratégie de réplication, la sécurisation des échanges et une gestion explicite des requêtes vers les stores répartis sur plusieurs instances.
