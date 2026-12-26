# API contract

Public: `GET /api/health`, `GET /api/matches`, `GET /api/matches/{id}/balls?since=n`, and `/ws?matchId=demo&since=n`. Auth: `POST /api/auth/signup`, `/api/auth/login`. Protected fan routes: prediction and chat. Admin-only: `POST /api/matches/{id}/simulate`.
