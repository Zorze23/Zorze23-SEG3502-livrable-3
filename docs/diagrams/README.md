# Diagrammes du livrable 3 (Mermaid)

Sources Mermaid des figures du rapport `docs/livrable3.md`. Le workflow `diagrammes.yml` les rend en PNG avec
`@mermaid-js/mermaid-cli` à chaque modification. Rendu local : `npx -p @mermaid-js/mermaid-cli mmdc -i architecture.mmd -o architecture.png -s 2`.

| Fichier | Figure |
|---|---|
| `architecture.mmd` | Architecture propre (couches et ports) |
| `deploiement.mmd` | Diagramme de déploiement Docker Compose |
| `wireframe.mmd` | Maquette filaire de l'écran « Randonnées ouvertes » |
| `storyboard-*.mmd` | Storyboards : connexion, déconnexion, créer une randonnée, s'inscrire |
