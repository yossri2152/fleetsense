"""Indexe data/manuals/*.md : un morceau par section '## ' (idempotent)."""
import pathlib

import psycopg

from app.config import DB_DSN
from app.llm import embed

MANUALS = pathlib.Path(__file__).resolve().parents[2] / "data" / "manuals"


def vec(v: list[float]) -> str:
    return "[" + ",".join(f"{x:.6f}" for x in v) + "]"


def sections(text: str):
    title, current, body = None, None, []
    for line in text.splitlines():
        if line.startswith("## "):
            if current:
                yield current, "\n".join(body).strip()
            current, body = line[3:].strip(), []
        elif current:
            body.append(line)
    if current:
        yield current, "\n".join(body).strip()


def main():
    with psycopg.connect(DB_DSN) as conn:
        for path in sorted(MANUALS.glob("*.md")):
            items = [(s, b) for s, b in sections(path.read_text(encoding="utf-8")) if b]
            vectors = embed([f"search_document: {s}. {b}" for s, b in items])
            conn.execute("DELETE FROM doc_chunk WHERE source = %s", (path.stem,))
            for (s, b), v in zip(items, vectors):
                conn.execute(
                    "INSERT INTO doc_chunk (source, section, content, embedding) "
                    "VALUES (%s, %s, %s, %s::vector)",
                    (path.stem, s, b, vec(v)),
                )
            print(f"{path.name}: {len(items)} sections indexees")
        conn.commit()


if __name__ == "__main__":
    main()