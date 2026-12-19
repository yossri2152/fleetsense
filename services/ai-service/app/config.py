import os

OLLAMA_URL = os.getenv("OLLAMA_URL", "http://localhost:11434")
EMBED_MODEL = os.getenv("EMBED_MODEL", "nomic-embed-text")
CHAT_MODEL = os.getenv("CHAT_MODEL", "qwen2.5:3b")
DB_DSN = (
    f"host={os.getenv('DB_HOST', 'localhost')} port=5432 dbname=fleetsense "
    f"user=fleetsense password={os.getenv('DB_PASSWORD', 'change_me_locally')}"
)
TOP_K = 4
# Score de similarite minimal (cosinus) : en dessous, on ne repond pas. A ajuster apres mesure.
MIN_SCORE = float(os.getenv("MIN_SCORE", "0.40"))