# 🏎️ Car Racing 2D — Java Swing + Sockets + MySQL (XAMPP)

Jeu de course 2D multijoueur (2 joueurs) en réseau TCP, avec authentification
et persistance via une base **MySQL** hébergée sous **XAMPP**.

---

## 1. Prérequis

- **JDK 17+** (testé avec JDK 21)
- **XAMPP** (Apache + MySQL) — https://www.apachefriends.org
- VS Code (ou n'importe quel IDE Java) — optionnel

Le driver MySQL est déjà inclus dans `lib/mysql-connector-j.jar`.

---

## 2. Création de la base de données

1. Lancer **XAMPP Control Panel** et démarrer **Apache** + **MySQL**.
2. Ouvrir http://localhost/phpmyadmin
3. Onglet **Importer** → choisir le fichier `sql/racing.sql` → **Exécuter**.

Le script crée la base `carracing` et les tables :

| Table   | Colonnes                                  |
|---------|-------------------------------------------|
| joueur  | id (PK, auto), nom (unique), prenom, password, score |
| course  | code (PK), nom, creator_id (FK → joueur.id) |

> ℹ️ Les courses sont temporaires : créées à l'ouverture d'une room et
> supprimées automatiquement à la fin du match.

---

## 3. Paramètres de connexion

Par défaut, le serveur se connecte à :

```
URL  : jdbc:mysql://localhost:3306/carracing
USER : root
PASS : (vide)
```

Ce sont les valeurs par défaut de XAMPP. Si vous avez modifié le mot de passe
root, deux options :

**Option A — modifier le code** (`src/db/Database.java`, lignes `DEFAULT_*`)
puis recompiler.

**Option B — variables d'environnement** (recommandé) :

```bash
export DB_URL="jdbc:mysql://localhost:3306/carracing"
export DB_USER="root"
export DB_PASS="monMotDePasse"
```

(Sous Windows : `set DB_PASS=monMotDePasse` avant de lancer le serveur.)

---

## 4. Compilation

**Linux / macOS :**
```bash
./build.sh
```

**Windows :**
```bat
build.bat
```

---

## 5. Lancement

**Serveur** (une seule fois) :
```bash
./run-server.sh        # ou run-server.bat
```

**Client** (lancer 2 fois pour 2 joueurs) :
```bash
./run-client.sh        # ou run-client.bat
```

---

## 6. Utilisation dans VS Code

1. Installer l'extension **Extension Pack for Java** (Microsoft).
2. Ouvrir le dossier du projet.
3. VS Code détecte automatiquement `lib/` comme classpath
   (ou utiliser `.vscode/settings.json` avec `"java.project.referencedLibraries": ["lib/**/*.jar"]`).
4. Lancer `server.Server` puis `client.MainFrame`.

---

## 7. Structure

```
CarRacing2D/
├── lib/                      ← mysql-connector-j.jar
├── sql/racing.sql            ← script à importer dans phpMyAdmin
├── src/
│   ├── common/  (Constants, Protocol, Track)
│   ├── server/  (Server, ClientHandler, Race, Car)
│   ├── client/  (MainFrame, GamePanel, NetClient, KeyConfig…)
│   └── db/      (Database — MySQL)
├── build.sh / build.bat
├── run-server.sh / .bat
└── run-client.sh / .bat
```

---

## 8. Dépannage

| Erreur | Solution |
|--------|----------|
| `Communications link failure` | MySQL n'est pas démarré dans XAMPP. |
| `Unknown database 'carracing'` | Importer `sql/racing.sql` dans phpMyAdmin. |
| `Access denied for user 'root'` | Mot de passe XAMPP différent → variable `DB_PASS`. |
| `ClassNotFoundException com.mysql.cj.jdbc.Driver` | Recompiler avec `lib/*` dans le classpath. |
