
# Befund-MVP (Spring + Kafka + MinIO + FastAPI)

## Schnellstart
```bash
docker compose up -d --build
# MinIO Konsole: http://localhost:9001  (minio / minio12345)
# API:           http://localhost:8080
# STT Worker:    http://localhost:8000/health
```
MinIO: Bucket **befund** wird beim ersten Upload automatisch erzeugt.
Lege die Templates im Bucket unter `templates/` ab (oder nutze die mitgelieferten DOCX-Dateien).

## Audio-Flow
1) **Frontend** zeichnet via `MediaRecorder` Audio auf und sendet `multipart/form-data` an `POST /api/audio`.
2) **API (Spring)**: lädt Datei nach MinIO → publisht Kafka-Event `audio.uploaded`.
3) **STT-Worker (FastAPI/Python)**: konsumiert `audio.uploaded`, lädt Audio aus MinIO, transkribiert (Platzhalter), publisht `transcription.completed`.
4) **Renderer**: `POST /api/render` füllt ein DOCX-Template mit JSON-Daten und gibt eine **presigned URL** zurück.

> Hinweis (Presigned URLs): Der Link zeigt auf `http://minio:9000/...`. Die API ersetzt das zu `http://localhost:9000/...` via `MINIO_PUBLIC_URL`.

## Template Rendering nutzen
```bash
# Beispiel-Request
POST http://localhost:8080/api/render
{
  "templateKey": "templates/kardiologie_echo.docx",
  "data": { "patient_name": "Max Mustermann", "date": "2025-08-12" }
}
```
Antwort enthält `{ "url": "http://localhost:9000/..." }`.

## Frontend Wizard
Öffne `frontend/wizard.html` im Browser. Er erzeugt JSON-Payloads (Echo/CKD/Dialyse) und ruft `/api/render` direkt auf.

## Services
- `api/` Spring Boot 3.3 (Upload, Kafka Producer, MinIO, Render, Rechner)
- `stt/` FastAPI (Kafka Consumer, MinIO, Fake-Transcribe — später Whisper/Vosk)
- `frontend/` statischer Wizard

## Build-Hinweis
Der API-Dockerfile nutzt das offizielle **gradle**-Image (keine Wrapper-Dateien nötig).
