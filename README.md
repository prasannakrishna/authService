# authService

kubectl create token admin-user -n kubernetes-dashboard --duration=24h
run above to generate token for kubernate login

(Generate a fresh token with the command above. Never paste tokens into this file.)
Your access URLs:
- Tyk Gateway: http://localhost:30080 — 15 APIs registered (port-forward active)
- K8s Dashboard: https://localhost:8443 — use a token generated with the command above (port-forward active)