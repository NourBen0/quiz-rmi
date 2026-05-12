#!/bin/bash
# start.sh
echo "╔══════════════════════════════════════╗"
echo "║     Quiz RMI — Démarrage système     ║"
echo "╚══════════════════════════════════════╝"

# 1. LoadBalancer + Réplicateur
echo ""
echo "▶ Démarrage LoadBalancer (port 1098)..."
java -cp out server.StartLoadBalancer 1098 &
LB_PID=$!
sleep 2

# 2. Serveur 1
echo "▶ Démarrage Serveur 1 (port 1099)..."
java -cp out server.StartQuizServer SRV1 1099 localhost &
SRV1_PID=$!
sleep 1

# 3. Serveur 2
echo "▶ Démarrage Serveur 2 (port 1100)..."
java -cp out server.StartQuizServer SRV2 1100 localhost &
SRV2_PID=$!
sleep 1

echo ""
echo "╔══════════════════════════════════════╗"
echo "║  Système opérationnel                ║"
echo "║  LB   : rmi://localhost:1098         ║"
echo "║  SRV1 : rmi://localhost:1099         ║"
echo "║  SRV2 : rmi://localhost:1100         ║"
echo "╚══════════════════════════════════════╝"
echo ""
echo "▶ Lancement du client..."
java -cp out client.QuizClient

# Nettoyage à la sortie
kill $SRV1_PID $SRV2_PID $LB_PID 2>/dev/null
echo "Système arrêté."