CREATE TABLE IF NOT EXISTS doc_chunk (
  id        BIGSERIAL PRIMARY KEY,
  source    TEXT NOT NULL,
  section   TEXT NOT NULL,
  content   TEXT NOT NULL,
  embedding vector(768) NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_doc_chunk_embedding
  ON doc_chunk USING hnsw (embedding vector_cosine_ops);