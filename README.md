# Gestion des réservations de salles

Application client-serveur : Swing, Threads, sockets TCP, JDBC (MySQL), sérialisation et fichiers.

## Lancer le projet

1. Démarrer MySQL (XAMPP ou WAMP), ouvrir phpMyAdmin > onglet SQL, exécuter `sql/ReservationDB.sql`.
2. Ouvrir le dossier dans IntelliJ (le driver `lib/mariadb-java-client-2.7.6.jar` est déjà ajouté).
   Identifiants MySQL dans `reservation.db.DatabaseConnection` (root, mot de passe vide par défaut).
3. Lancer `reservation.server.ReservationServer` (port 5000).
4. Lancer `reservation.client.LoginFrame` (plusieurs fois pour plusieurs clients).

Comptes : `admin@ensas.ma / admin123` (ADMIN), `ahmed@ensas.ma / ahmed123`, `riyad@ensas.ma / riyad123`, `sara@ensas.ma / sara123`.

## Architecture

| Package | Classes | Rôle |
|---|---|---|
| `model` | Utilisateur, Salle, Reservation, Statistiques | Données, `Serializable` |
| `db` | DatabaseConnection, UtilisateurDAO, SalleDAO, ReservationDAO | JDBC, CRUD, `PreparedStatement`, transactions |
| `net` | Request, Response, TypeRequete | Objets échangés (`ObjectInputStream` / `ObjectOutputStream`) |
| `server` | ReservationServer, ClientHandler, ReservationService | `ServerSocket` port 5000, un thread par client, logique synchronisée |
| `client` | ReservationClient, LoginFrame, MainFrame, DashboardPanel, ReservationsPanel, SallesPanel | Interface Swing, appels réseau dans des `SwingWorker` |
| `util` | Journal, FichierService | `logs.txt`, export CSV, sauvegarde binaire |
| `test` | TestCrud, TestConcurrence | Tests automatiques |

## Réservations concurrentes

- Côté Java : les méthodes de réservation de `ReservationService` sont `synchronized`.
- Côté base (garantie demandée) : `ReservationDAO.ajouter` / `modifier` ouvrent une transaction, verrouillent la salle
  (`SELECT ... FROM Salle WHERE id = ? FOR UPDATE`), vérifient le chevauchement
  (`heureDebut < nouvelleFin AND heureFin > nouveauDebut`, hors réservations annulées), insèrent puis `commit`.
  Une seconde transaction sur la même salle attend le verrou puis voit la première réservation : elle est refusée
  avec le message « Salle indisponible ».

## Fichiers

- `logs.txt` : date, utilisateur, opération, résultat (chaque requête côté serveur, et les opérations de fichiers côté client).
- Menu Fichier : export CSV, sauvegarde binaire des réservations (sérialisation), relecture de la sauvegarde.

## Tests (serveur lancé)

| Test | Comment | Résultat attendu |
|---|---|---|
| Authentification et CRUD | lancer `reservation.test.TestCrud` | 15 tests OK |
| 3 clients simultanés + réservations concurrentes | lancer `reservation.test.TestConcurrence` | 1 réservation acceptée, 2 refusées |
| Fichiers et CSV | `logs.txt`, `test-reservations.csv`, `test-reservations.dat` créés par TestCrud ; menu Fichier dans l'interface | fichiers présents |
| Perte de connexion | arrêter le serveur pendant qu'un client est ouvert, cliquer sur Actualiser | message « Connexion perdue », proposition de reconnexion, mode hors ligne |
