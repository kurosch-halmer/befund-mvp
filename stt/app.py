from fastapi import FastAPI
from pydantic import BaseModel
import os, json, tempfile, pathlib
from minio import Minio
from confluent_kafka import Producer, Consumer
from faster_whisper import WhisperModel
import logging

KAFKA_BOOTSTRAP = os.getenv("KAFKA_BOOTSTRAP_SERVERS", "redpanda:9092")
MINIO_ENDPOINT = os.getenv("MINIO_ENDPOINT", "http://minio:9000").replace("http://","").replace("https://","")
MINIO_ACCESS = os.getenv("MINIO_ACCESS_KEY", "minio")
MINIO_SECRET = os.getenv("MINIO_SECRET_KEY", "minio12345")
BUCKET = os.getenv("MINIO_BUCKET", "befund")

# Whisper-Config (für CPU optimiert)
WHISPER_MODEL = os.getenv("WHISPER_MODEL", "small")          # tiny/base/small/medium/large-v3
WHISPER_COMPUTE = os.getenv("WHISPER_COMPUTE_TYPE", "int8")  # int8 / int8_float16 / float32

minio_client = Minio(MINIO_ENDPOINT, access_key=MINIO_ACCESS, secret_key=MINIO_SECRET, secure=False)
producer = Producer({'bootstrap.servers': KAFKA_BOOTSTRAP})

# Model einmalig laden
model = WhisperModel(WHISPER_MODEL, device="cpu", compute_type=WHISPER_COMPUTE)

app = FastAPI(title="STT Worker")
logging.basicConfig(level=logging.INFO, format="%(asctime)s [%(levelname)s] %(message)s", force=True)
logger = logging.getLogger("stt")


class AudioUploadedEvent(BaseModel):
    jobId: str
    userId: str
    s3Uri: str
    language: str = "de-AT"
    durationSec: float | None = None
    createdAt: str

def publish(topic: str, key: str, payload: dict):
    producer.produce(topic, key=key, value=json.dumps(payload).encode("utf-8"))
    producer.flush()

def transcribe_file(path: str, lang_hint: str | None):
    # 'de-AT' -> 'de'
    lang = (lang_hint or "de").split("-")[0].lower()
    segments, info = model.transcribe(
        path,
        language=lang,
        vad_filter=True,
        beam_size=1,                # schnell
        word_timestamps=False
    )
    text = " ".join(seg.text.strip() for seg in segments).strip()
    return text

def consume_loop():
    c = Consumer({
        'bootstrap.servers': KAFKA_BOOTSTRAP,
        'group.id': 'stt-workers',
        'auto.offset.reset': 'earliest',
        'enable.partition.eof': False
    })
    c.subscribe(["audio.uploaded"])
    from time import sleep
    while True:
        msg = c.poll(1.0)
        if msg is None or msg.error():
            continue
        try:
            event = AudioUploadedEvent.model_validate_json(msg.value())
            _, path = event.s3Uri.split("s3://",1)
            bucket, key = path.split("/",1)
            logger.info("STT received %s (%s)", event.jobId, key)
            # Objekt aus MinIO lokal puffern
            resp = minio_client.get_object(bucket, key)
            suffix = pathlib.Path(key).suffix or ".wav"
            with tempfile.NamedTemporaryFile(delete=False, suffix=suffix) as tmp:
                for d in resp.stream(32*1024):
                    tmp.write(d)
                tmp_path = tmp.name

            text = transcribe_file(tmp_path, event.language)
            logger.info("STT published %s (%d chars)", event.jobId, len(text))
            publish("transcription.completed", event.jobId, {
                "jobId": event.jobId,
                "userId": event.userId,
                "text": text,
                "language": event.language,
                "createdAt": event.createdAt
            })
            print(f"[STT] processed {event.jobId} -> {len(text)} chars")
        except Exception as e:
            print("Worker failed:", e)
            sleep(0.5)
            logger.exception("STT worker failed for job %s", getattr(event, "jobId", "?"))

@app.on_event("startup")
def startup():
    import threading
    t = threading.Thread(target=consume_loop, daemon=True)
    t.start()

@app.get("/health")
def health():
    return {"status":"ok","model":WHISPER_MODEL,"compute":WHISPER_COMPUTE}
