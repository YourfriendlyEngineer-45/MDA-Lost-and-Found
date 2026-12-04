Monlimar Development Academy Inc - Lost and Found
MDA Portal - TUP Style, Pink and White

RUN LOCALLY
1. Open in Eclipse
2. Run src/monlimar/SimpleLostAndFound.java
3. Open http://localhost:8000
4. Login: Role, Name, ID

RUN ON RENDER
1. Push to Public Git Repo
2. Render - New Web Service - Connect Repo
3. Build: docker build
4. Start: java -cp out monlimar.SimpleLostAndFound
5. Port: 8000
6. Set Env in Render: PORT=8000

FILES
WebContent/index.html - HTML only
WebContent/css/style.css - CSS only
WebContent/js/app.js - JS only
WebContent/logo.jpg - Real Monlimar Logo, just put it
src/monlimar/Item.java - Item
src/monlimar/SimpleLostAndFound.java - Server + API
Dockerfile - Render
README.txt - This file

RULES
Unclaimed Items - Top, never Bottom
Claimed Items - Bottom in History, never Top
Photo always stays as Proof of Evidence and History
Photo never disappears if Claimed or Unclaimed
Claimed does not move to Top

API
GET /api/items - Unclaimed first, Claimed last
POST /api/add - Add item
POST /api/claim - Mark claimed, photo stays

SEED
Aquaflask - Personal Belongings - Unclaimed - Top
Scientific Calculator - Electronics - Claimed - Bottom
