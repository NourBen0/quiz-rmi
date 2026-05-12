# Quiz Distribué Java RMI

<div align="center">

# 🧠 Quiz Distribué avec Java RMI

### Architecture Distribuée • Load Balancer • Réplication • Tolérance aux Pannes

![Java](https://img.shields.io/badge/Java-17-orange?style=for-the-badge&logo=java)
![RMI](https://img.shields.io/badge/Java-RMI-blue?style=for-the-badge)
![Architecture](https://img.shields.io/badge/Architecture-Distributed-success?style=for-the-badge)
![Status](https://img.shields.io/badge/Status-Completed-brightgreen?style=for-the-badge)

</div>

---

# 📌 Présentation

Ce projet implémente un système de **Quiz Distribué** basé sur la technologie **Java RMI (Remote Method Invocation)**.

L’objectif principal est de mettre en pratique les concepts fondamentaux des **architectures logicielles distribuées** :

- Communication distante entre objets Java
- Architecture Client / Serveur
- Répartition de charge (Load Balancer)
- Réplication des services
- Tolérance aux pannes
- Gestion des sessions distribuées
- Affinité de session
- Haute disponibilité

Le système est conçu autour d’un **Load Balancer central** qui distribue les requêtes clients entre plusieurs serveurs de quiz grâce à une politique **Round-Robin**.

---

# 🏗️ Architecture Générale

```text
                    ┌───────────────────┐
                    │   Quiz Client     │
                    │   (QuizClient)    │
                    └─────────┬─────────┘
                              │ RMI
                              ▼
              ┌────────────────────────────┐
              │      Load Balancer         │
              │    StartLoadBalancer       │
              │         Port 1098          │
              └──────────┬───────┬─────────┘
                         │       │
             Round Robin │       │ Round Robin
                         ▼       ▼

          ┌─────────────────┐   ┌─────────────────┐
          │   Quiz Server   │   │   Quiz Server   │
          │      SRV1       │   │      SRV2       │
          │    Port 1099    │   │    Port 1100    │
          └─────────────────┘   └─────────────────┘
```

---

# ⚙️ Technologies Utilisées

| Technologie | Description |
|---|---|
| Java | Langage principal |
| Java RMI | Communication distante |
| TCP/IP | Transport réseau |
| Bash | Scripts d’automatisation |
| JVM | Exécution des composants |
| Git / GitHub | Versioning du projet |

---

# 📁 Structure du Projet

```text
quiz-rmi-final/
│
├── src/
│   │
│   ├── server/
│   │   ├── IQuizService.java
│   │   ├── Question.java
│   │   ├── QuizServer.java
│   │   ├── LoadBalancer.java
│   │   ├── StartQuizServer.java
│   │   └── StartLoadBalancer.java
│   │
│   └── client/
│       └── QuizClient.java
│
├── out/
├── build.sh
├── start.sh
├── README.md
└── .gitignore
```

---

# 🚀 Fonctionnalités

## ✅ Communication Distribuée

Utilisation de Java RMI pour l’invocation distante de méthodes.

---

## ✅ Load Balancer

Répartition automatique des requêtes entre plusieurs serveurs.

Algorithme utilisé :

```text
Round-Robin
```

Exemple :

```text
Client 1 → SRV1
Client 2 → SRV2
Client 3 → SRV1
```

---

## ✅ Réplication des Serveurs

Le système utilise plusieurs instances identiques du serveur :

- SRV1
- SRV2

Cela améliore :

- la disponibilité
- la scalabilité
- la tolérance aux pannes

---

## ✅ Tolérance aux Pannes

En cas d’arrêt d’un serveur :

1. Le Load Balancer détecte l’erreur
2. Le serveur est retiré de la rotation
3. Les requêtes sont redirigées automatiquement

---

## ✅ Gestion des Sessions

Chaque client possède :

- un identifiant unique de session
- un score indépendant
- un historique isolé

---

# 🔌 Ports Utilisés

| Composant | Port |
|---|---|
| Load Balancer | 1098 |
| Serveur SRV1 | 1099 |
| Serveur SRV2 | 1100 |

---

# 🧩 Interface Remote

```java
public interface IQuizService extends Remote {

    String startSession() throws RemoteException;

    Question getQuestion(String sessionId)
            throws RemoteException;

    boolean submitAnswer(String sessionId, int answer)
            throws RemoteException;

    int getScore(String sessionId)
            throws RemoteException;

    void endSession(String sessionId)
            throws RemoteException;
}
```

---

# 🔄 Cycle d’une Requête

## 1️⃣ Découverte du Service

```java
Registry registry =
    LocateRegistry.getRegistry("localhost", 1098);

IQuizService service =
    (IQuizService) registry.lookup("QuizService");
```

---

## 2️⃣ Création de Session

```java
String sessionId = service.startSession();
```

---

## 3️⃣ Questions / Réponses

```java
Question q = service.getQuestion(sessionId);

service.submitAnswer(sessionId, answer);
```

---

## 4️⃣ Score Final

```java
int score = service.getScore(sessionId);
```

---

# 🛠️ Compilation

## Linux / macOS

```bash
chmod +x build.sh
./build.sh
```

---

## Windows (Git Bash)

```bash
bash build.sh
```

---

# ▶️ Exécution

## Démarrer le système complet

```bash
chmod +x start.sh
./start.sh
```

Ou sous Windows :

```bash
bash start.sh
```

---

# 📜 Script build.sh

```bash
#!/bin/bash

set -e

mkdir -p out

find src -name '*.java' > /tmp/sources.txt

javac -d out @/tmp/sources.txt

echo "Compilation terminée."
```

---

# 📜 Script start.sh

```bash
#!/bin/bash

echo "Démarrage du Load Balancer..."
java -cp out server.StartLoadBalancer 1098 &

sleep 2

echo "Démarrage du serveur SRV1..."
java -cp out server.StartQuizServer SRV1 1099 localhost &

sleep 1

echo "Démarrage du serveur SRV2..."
java -cp out server.StartQuizServer SRV2 1100 localhost &

sleep 1

echo "Lancement du client..."
java -cp out client.QuizClient
```

---

# 💡 Concepts d’Architecture Utilisés

| Concept | Implémentation |
|---|---|
| Client / Serveur | Java RMI |
| Proxy Pattern | Stub RMI |
| Load Balancing | Round-Robin |
| Fault Tolerance | Réplication |
| Distributed Systems | JVM multiples |
| Session Affinity | Mapping Session → Serveur |

---

# 📊 Avantages de l’Architecture

✅ Scalabilité horizontale  
✅ Haute disponibilité  
✅ Isolation des pannes  
✅ Transparence réseau  
✅ Répartition équitable de la charge  
✅ Architecture modulaire  
✅ Facilité d’extension

---

# 📚 Prérequis

- Java JDK 8+
- Git
- Bash / Git Bash
- Ports libres : 1098, 1099, 1100

---

# 🧪 Exemple d’Exécution

```text
Load Balancer démarré sur le port 1098

Serveur SRV1 démarré sur le port 1099

Serveur SRV2 démarré sur le port 1100

Connexion au service Quiz...

Session créée : 4b3f-7d9a

Question :
Quelle est la capitale de la Tunisie ?

1. Alger
2. Tunis
3. Rabat
4. Tripoli

Votre réponse : 2

Bonne réponse !
```

---

# 🎓 Objectifs Pédagogiques

Ce projet permet de comprendre :

- le fonctionnement interne de Java RMI
- les systèmes distribués
- les architectures multi-serveurs
- les mécanismes de réplication
- la communication réseau en Java
- les patrons architecturaux distribués

---

# 👨‍💻 Auteur
Nour Ben Brahim


# ⭐ GitHub

Si ce projet vous plaît :

⭐ Star le repository  
🍴 Fork le projet  
📌 Partagez-le

---
