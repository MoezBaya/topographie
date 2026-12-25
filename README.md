# Topographie : OCR de fiche manuscrite et calcul de cubature

Le projet extrait par OCR le tableau d'une « Fiche de contrôle topographique » photographiée, laisse l'utilisateur corriger les valeurs, puis calcule le volume de terrassement (déblai, remblai).

```
Navigateur (React)  ──►  Spring Boot (module topographie)  ──►  Service OCR (FastAPI, localhost:8000)
                                  │                                   OpenCV + PaddleOCR
                                  └──►  MariaDB (Flyway V12)
```

| Dossier | Contenu |
|---|---|
| `backend/` | Module Spring Boot `com.example.projet_mission.topographie` (architecture hexagonale), migration Flyway V12, tests |
| `ocr-service/` | Service Python FastAPI + OpenCV + PaddleOCR |
| `frontend/` | React 18 + Vite : upload, tableau éditable, cubature, historique |

## 1. Lancement

### a) Service OCR (Python 3.11+)

```bash
cd ocr-service
python -m venv .venv && source .venv/bin/activate     # Windows : .venv\Scripts\activate
pip install -r requirements.txt
uvicorn main:app --host 127.0.0.1 --port 8000
```

- Au premier lancement, PaddleOCR télécharge ses modèles (quelques centaines de Mo). Le préchargement se fait au démarrage.
- `--host 127.0.0.1` : le service n'est joignable qu'en local (exigence de sécurité). Ne l'exposez pas sur le réseau.
- Test rapide : `curl http://127.0.0.1:8000/health`
- Les versions de `paddleocr` (2.10) et `paddlepaddle` (2.6) sont figées volontairement : l'API (`use_angle_cls`, `show_log`) a changé en PaddleOCR 3.x.

### b) Backend Spring Boot

Copiez dans votre projet existant :

- `backend/src/main/java/com/example/projet_mission/topographie/**` vers le même chemin ;
- `backend/src/main/resources/db/migration/V12__creer_tables_topographie.sql` (renumérotez si V12 est déjà pris) ;
- `backend/src/test/java/.../topographie/**` pour les tests.

**Dépendances à ajouter au `pom.xml`** (celles déjà présentes sont inutiles) :

```xml
<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-flyway</artifactId></dependency>
<dependency><groupId>org.flywaydb</groupId><artifactId>flyway-mysql</artifactId></dependency>
<dependency><groupId>org.mariadb.jdbc</groupId><artifactId>mariadb-java-client</artifactId><scope>runtime</scope></dependency>
<!-- Swagger / OpenAPI : version à confirmer pour votre release de Spring Boot 4 -->
<dependency><groupId>org.springdoc</groupId><artifactId>springdoc-openapi-starter-webmvc-ui</artifactId><version>3.0.0</version></dependency>
```

**Configuration `application.yml`** :

```yaml
topographie:
  ocr:
    url: http://localhost:8000      # service Python (local uniquement)
    connect-timeout: 3s
    read-timeout: 120s              # l'OCR cellule par cellule peut être lent sur CPU

spring:
  servlet:
    multipart:
      max-file-size: 10MB
      max-request-size: 10MB
```

**Sécurité** : les endpoints portent `@PreAuthorize("hasAnyRole('DIRECTEUR','DIRECTEUR_LOGISTIQUE','CHEF_DE_PARC')")`. Cela suppose `@EnableMethodSecurity` dans votre configuration de sécurité JWT. Ajoutez-le s'il manque, sinon les annotations sont ignorées sans erreur.

```bash
mvn spring-boot:run
mvn test            # tests unitaires CubatureService et OcrTableParser
```

Swagger UI : `http://localhost:8080/swagger-ui.html`

### c) Frontend React

```bash
cd frontend
npm install
npm run dev          # http://localhost:5173 (proxy /v1 → http://localhost:8080)
```

Le JWT est lu dans `localStorage['token']` (clé modifiable dans `src/api/client.js`). Le champ « JWT » de l'en-tête sert à le coller pour un test autonome. Retirez `TokenBar` si votre application gère déjà la connexion.

## 2. API

| Méthode | URL | Rôle |
|---|---|---|
| POST | `/v1/api/topographie/ocr` | `multipart/form-data`, champ `image` (JPEG/PNG, 10 Mo max). Retourne `lignes[] = {profil, position, largeurTotale, cotePrecedente, coteLevee, confiance}` |
| POST | `/v1/api/topographie/profils` | `{projetId, profils[]}` : enregistre les profils corrigés (ajout, sans écraser l'existant) |
| GET | `/v1/api/topographie/profils?projetId=` | Profils enregistrés d'un projet |
| POST | `/v1/api/topographie/cubature` | `{projetId, nom?, profils[], distances[]}` → `{volumeDeblai, volumeRemblai, volumeTotal, volumeNet, details[]}` (enregistré) |
| GET | `/v1/api/topographie/cubatures[?projetId=]` | Liste résumée |
| GET | `/v1/api/topographie/cubatures/{id}` | Détail par segment |

Le service Python expose `POST /ocr/table` (champ `file`) et `GET /health`. Il retourne `[{cellule:{x,y,w,h}, texte, confiance, ligne, colonne}]`. Les champs `ligne` et `colonne` ont été ajoutés au contrat demandé pour reconstituer le tableau sans heuristique.

Les erreurs sont au format RFC 7807 (`ProblemDetail`) : 400 (données ou image invalides), 404, 409 (projet inexistant), 413, 503 (OCR indisponible).

## 3. Calcul de cubature

Méthode des sections (moyenne des aires) : **V = Σ [(Sᵢ + Sᵢ₊₁) / 2] × Lᵢ**

Hypothèses retenues (**à confirmer avec le métier**) :

1. **Section rectangulaire.** Chaque profil a plusieurs points (G1, A, D1). Sa surface vaut `largeur moyenne × épaisseur moyenne`, l'épaisseur étant la moyenne des différences `côte levée − côte précédente` sur ses points. Avec trois points identiques, on retrouve `S = largeurTotale × |différence|`.
2. **Convention de signe.** Côte levée > côte précédente = **déblai**. Côte levée < côte précédente = **remblai** (convention du cahier des charges).
3. **Pas de compensation dans une section.** Les parties déblai et remblai d'un même profil sont intégrées séparément.
4. `volumeTotal = déblai + remblai` (volume brut remué). `volumeNet = déblai − remblai` est fourni en complément.
5. Les lignes incomplètes (largeur ou côte manquante) sont ignorées. Un profil sans aucune ligne exploitable provoque une erreur explicite.
6. `distances` contient *n − 1* valeurs pour *n* profils distincts, dans l'ordre d'apparition des profils.

Exemple : 2 profils de largeur 5 m avec des épaisseurs de 1 m et 2 m, distance 20 m. On obtient S = 5 et 10 m², donc V = (5 + 10) / 2 × 20 = **150 m³**.

## 4. Limites connues

- **L'OCR sur écriture manuscrite a un taux d'erreur élevé.** PaddleOCR est entraîné surtout sur de l'imprimé.
- **La correction manuelle est obligatoire.** L'interface surligne les lignes à faible confiance (< 60 %) et refuse la validation si le profil ou la position manque. Une valeur illisible reste vide et n'est jamais devinée.
- Le parseur corrige des confusions courantes (`O→0`, `l/I→1`, `S→5`, `B→8`, `GI→G1`), qui ne remplacent pas la relecture.
- Le découpage suppose un **quadrillage visible et complet**. Photo floue, tableau sans traits ou très déformé (perspective forte) : l'API répond « aucun tableau détecté ». Le redressement ne corrige qu'une légère inclinaison. Photographiez la fiche à plat, bien éclairée, sans ombre.
- La structure des colonnes est fixe : Profil, Position, Largeur, Côte préc., Côte levée, Différence, Observations. Le nom du profil, écrit une fois pour trois lignes, est propagé aux lignes suivantes.
- La géométrie réelle des sections (rectangulaire, trapézoïdale…) doit être confirmée avant tout usage contractuel. Les volumes sont **indicatifs**.
- Pour améliorer la lecture du manuscrit, deux pistes : régler le prétraitement (`ocr_engine.py`, seuils de binarisation) sur vos vraies photos, ou entraîner/affiner un modèle de reconnaissance sur vos fiches.

## 5. Vérifications effectuées lors de la livraison

- **Service Python** : prétraitement, détection de grille et API testés sur une image synthétique inclinée de 1,5° avec un moteur OCR simulé. 49 cellules sur 7×7 ont été détectées, l'inclinaison corrigée, et les erreurs 415/422 vérifiées. **PaddleOCR lui-même n'a pas été exécuté** (téléchargement de modèles non disponible dans l'environnement de génération).
- **Logique métier Java** (cubature, validations, parseur OCR) : compilée et exécutée hors Spring. Les cas de `CubatureServiceTest` et `OcrTableParserTest` ont été rejoués dans un harnais simple.
- **Frontend** : `vite build` réussi.
- **À faire de votre côté** : la compilation complète du backend (Spring Boot 4, JPA, Flyway, RestClient) et l'exécution de `mvn test` n'ont **pas** pu être faites ici, Maven Central étant inaccessible. Lancez `mvn test` à l'intégration et signalez toute divergence d'API propre à votre version de Spring Boot 4.

## 6. Structure

```
backend/src/main/java/com/example/projet_mission/topographie/
├── domain/        model (ProfilTopographique, PositionProfil, ResultatCubature…), port (OcrPort, ProfilRepository, CubatureRepository), exception
├── application/   TopographieService, CubatureService, OcrTableParser, command/, dto/
└── infrastructure/
    ├── persistence/  entités JPA, mappers, adaptateurs
    ├── ocr/          OcrClient (RestClient), OcrResponse, OcrProperties, OcrConfig
    └── web/          TopographieController, TopographieExceptionHandler, dto/
```

Écarts par rapport à la structure demandée (tous motivés par un besoin fonctionnel) :

- le tableau `cubature_topo` et son détail `cubature_segment_topo` sont créés dans la même migration V12, car `GET /cubatures` exige de persister les résultats ;
- `CubatureRepository` (port), `OcrTableParser`, `LigneExtraiteDto` et `CelluleOcr` complètent les classes prévues ;
- `ProfilJpaEntity` ne comporte pas de colonne « différence » : elle est recalculée.
