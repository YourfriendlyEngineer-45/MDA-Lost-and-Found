# Monlimar Development Academy Inc - Lost and Found
MDA Portal - TUP Style, Pink and White

## Fixes
- Frontend uses API
- Add Image limit 2MB, type must be image - now in BOTH frontend and backend
- Dockerfile to bin
- Future date blocked - now in BOTH
- Logo - Put your own logo.jpg in WebContent/logo.jpg. Not included, you fix later.
- Name can't have numbers, ID can't have letters - now in BOTH
- Adaptive layout for Desktop and Mobile
- Refresh keeps you logged in - sessionStorage
- Backend mirrors frontend: /api/login, /api/add, /api/claim
- FIX: placeholder check was too loose - dd zeros -> base64 all A slipped through. Now only exact Name placeholder allowed.

## Run
```bash
javac -d bin src/monlimar/*.java
java -cp bin monlimar.SimpleLostAndFound
```
Open http://localhost:8000
