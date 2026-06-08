# 🗺️ Lab 13 – Application de Localisation avec OpenStreetMap

> **Cours :** Programmation Mobile – Android avec Java  
> **Technologie :** Android (Java) · osmdroid · Volley · PHP · MySQL

---

## 📋 Présentation

Application Android complète qui permet de :
- 📍 Récupérer la position GPS de l'appareil en temps réel
- 🗺️ Afficher une carte interactive **OpenStreetMap** (via osmdroid)
- 💾 **Enregistrer** la position sur un serveur PHP/MySQL
- 📋 **Charger et afficher** toutes les positions enregistrées sous forme de marqueurs

---

## 🗂️ Structure du projet

```
MapApplication/
├── app/
│   ├── build.gradle.kts                          ← Dépendances Android
│   └── src/main/
│       ├── AndroidManifest.xml                   ← Permissions & activités
│       ├── java/com/example/mapapplication/
│       │   ├── MainActivity.java                 ← Écran principal (GPS + permissions)
│       │   ├── GoogleMapActivity.java            ← Écran carte OSM + réseau
│       │   └── LocationModel.java                ← Modèle de données
│       └── res/
│           ├── layout/
│           │   ├── activity_main.xml             ← Layout écran principal
│           │   └── activity_google_map.xml       ← Layout écran carte
│           ├── values/
│           │   ├── strings.xml
│           │   ├── colors.xml
│           │   └── themes.xml
│           └── xml/
│               ├── network_security_config.xml   ← Autorise HTTP vers 10.0.2.2
│               ├── backup_rules.xml
│               └── data_extraction_rules.xml
├── gradle/
│   └── libs.versions.toml                        ← Catalogue de versions
├── build.gradle.kts
├── settings.gradle.kts
├── backend/
│   ├── config.php                                ← Connexion PDO MySQL
│   ├── save_location.php                         ← API POST : enregistrer position
│   ├── get_locations.php                         ← API GET  : récupérer positions
│   └── db_setup.sql                              ← Création BDD + table
└── README.md
```

---

## ⚙️ Prérequis

| Outil | Version minimale |
|-------|-----------------|
| Android Studio | Hedgehog (2023.1.1) ou supérieur |
| JDK | 8+ |
| Android SDK | API 24 (Android 7.0) |
| XAMPP / WAMP | PHP 7.4+, MySQL 5.7+ |
| Émulateur Android | API 24+ |

---

## 🚀 Installation – Étape par Étape

### 1️⃣ Configurer la Base de Données

1. Démarrer **Apache** et **MySQL** dans XAMPP Control Panel
2. Ouvrir **phpMyAdmin** : [http://localhost/phpmyadmin](http://localhost/phpmyadmin)
3. Cliquer sur **« Importer »** → Sélectionner `backend/db_setup.sql`
4. Cliquer sur **« Exécuter »**

> La base `map_db` et la table `locations` sont créées automatiquement.  
> Des données de test (Paris, Casablanca, Marrakech) sont insérées.

### 2️⃣ Déployer le Backend PHP

Copier le dossier `backend/` dans le répertoire web de XAMPP :

```bash
# Windows XAMPP
Copier  backend/  →  C:\xampp\htdocs\map_backend\

# Linux / Mac
cp -r backend/  /opt/lampp/htdocs/map_backend/
```

Tester les endpoints dans le navigateur :
- `http://localhost/map_backend/get_locations.php` → doit retourner du JSON

### 3️⃣ Ouvrir le Projet Android

1. Lancer **Android Studio**
2. **File → Open** → Sélectionner le dossier `MapApplication/`
3. Attendre la synchronisation Gradle (peut prendre 2-3 minutes)
4. Vérifier que Gradle ne signale pas d'erreur dans le panneau du bas

### 4️⃣ Lancer l'Application

1. Créer ou démarrer un émulateur (**AVD Manager** → API 24+)
2. Cliquer sur ▶️ **Run**
3. L'application s'installe et démarre sur l'émulateur

---

## 📱 Utilisation de l'Application

### Écran Principal (`MainActivity`)

| Élément | Description |
|---------|-------------|
| **ID Appareil** | Affiche le `ANDROID_ID` unique de l'émulateur |
| **Coordonnées GPS** | Mis à jour en temps réel (lat/lng + précision) |
| **Statut** | Indique l'état des permissions et du GPS |
| **Bouton Ouvrir la Carte** | Navigue vers la carte OSM |

> Au premier lancement, une boîte de dialogue demande la **permission de localisation**.  
> Cliquer **Autoriser** pour continuer.

### Écran Carte (`GoogleMapActivity`)

| Bouton | Action |
|--------|--------|
| **💾 Enregistrer** | Envoie la position GPS actuelle au serveur PHP |
| **📋 Charger** | Récupère toutes les positions depuis MySQL et les affiche |
| **FAB 📍** | Centre la carte sur la position actuelle |

---

## 🌐 API Backend

### `POST /map_backend/save_location.php`

Enregistre une position GPS.

**Corps de la requête (POST params) :**
```
device_id=abc123&latitude=48.856613&longitude=2.352222
```

**Réponse succès :**
```json
{
  "success": true,
  "message": "Position enregistrée avec succès",
  "data": { "id": 5 }
}
```

---

### `GET /map_backend/get_locations.php`

Retourne la liste des positions. Paramètres optionnels :
- `device_id` – filtrer par appareil
- `limit` – max de résultats (défaut 50, max 200)
- `offset` – pagination

**Réponse :**
```json
{
  "success": true,
  "message": "4 localisation(s) trouvée(s)",
  "data": [
    {
      "id": 1,
      "device_id": "test_device_001",
      "latitude": 48.856613,
      "longitude": 2.352222,
      "timestamp": "2024-01-15 10:30:00"
    }
  ]
}
```

---

## 🔐 Permissions Android

| Permission | Utilité |
|-----------|---------|
| `ACCESS_FINE_LOCATION` | GPS précis |
| `ACCESS_COARSE_LOCATION` | Localisation réseau |
| `READ_PHONE_STATE` | État téléphone (déclarative) |
| `INTERNET` | Tuiles OSM + requêtes serveur |

> **Android 6.0+** : Les permissions de localisation sont demandées **à l'exécution** via une boîte de dialogue système.

---

## 🔧 Dépendances clés

```toml
# gradle/libs.versions.toml
osmdroid        = "6.1.18"    # Cartes OpenStreetMap
volley          = "1.2.1"     # Requêtes HTTP
material        = "1.11.0"    # Composants UI
constraintlayout = "2.1.4"   # Layouts flexibles
```

---

## ❗ Points Importants

### Émulateur vs Appareil Physique

| Situation | URL du serveur |
|-----------|---------------|
| Émulateur Android | `http://10.0.2.2/map_backend/` |
| Appareil physique (même Wi-Fi) | `http://192.168.1.X/map_backend/` |

Pour un appareil physique, modifier `BASE_URL` dans `GoogleMapActivity.java` et ajouter votre IP dans `network_security_config.xml`.

### Simuler le GPS dans l'émulateur

1. Émulateur démarré → cliquer sur **« ⋮ »** (trois points) à droite
2. Onglet **Location**
3. Entrer des coordonnées → cliquer **Send**

---

## 🛡️ Notes de Sécurité

> ⚠️ Ce projet est conçu pour l'**apprentissage en développement local**.  
> Pour une mise en production :
> - Utiliser **HTTPS** (supprimer `network_security_config.xml`)
> - Ajouter une **authentification API** (token JWT ou clé API)
> - Ne pas exposer les erreurs PDO au client
> - Hacher ou anonymiser les `device_id` sensibles

---

## 📚 Ressources

- [osmdroid Wiki](https://github.com/osmdroid/osmdroid/wiki)
- [OpenStreetMap](https://www.openstreetmap.org/)
- [Volley Documentation](https://google.github.io/volley/)
- [Android LocationManager Guide](https://developer.android.com/guide/topics/location)
- [PDO PHP Manual](https://www.php.net/manual/fr/book.pdo.php)
