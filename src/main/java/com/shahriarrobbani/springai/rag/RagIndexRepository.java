package com.shahriarrobbani.springai.rag;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class RagIndexRepository {

	private final JdbcTemplate jdbcTemplate;

	RagIndexRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
		this.jdbcTemplate.execute("""
				CREATE TABLE IF NOT EXISTS RAG_INDEX_LOCK (
					id INTEGER PRIMARY KEY,
					embedding_model VARCHAR(255) NOT NULL,
					embedding_dimensions INTEGER NOT NULL,
					updated_at TIMESTAMP NOT NULL
				)
				""");
		this.jdbcTemplate.execute("""
				CREATE TABLE IF NOT EXISTS RAG_SOURCE (
					source VARCHAR(512) PRIMARY KEY,
					content_hash VARCHAR(64) NOT NULL,
					embedding_model VARCHAR(255) NOT NULL,
					chunk_count INTEGER NOT NULL,
					updated_at TIMESTAMP NOT NULL
				)
				""");
	}

	Optional<IndexLock> findLock() {
		return this.jdbcTemplate.query(
				"SELECT embedding_model, embedding_dimensions FROM RAG_INDEX_LOCK WHERE id = 1",
				(rs, rowNum) -> new IndexLock(rs.getString(1), rs.getInt(2))).stream().findFirst();
	}

	void saveLock(String embeddingModel, int dimensions) {
		int updated = this.jdbcTemplate.update("""
				UPDATE RAG_INDEX_LOCK
				SET embedding_model = ?, embedding_dimensions = ?, updated_at = CURRENT_TIMESTAMP
				WHERE id = 1
				""", embeddingModel, dimensions);
		if (updated == 0) {
			this.jdbcTemplate.update("""
					INSERT INTO RAG_INDEX_LOCK (id, embedding_model, embedding_dimensions, updated_at)
					VALUES (1, ?, ?, CURRENT_TIMESTAMP)
					""", embeddingModel, dimensions);
		}
	}

	List<SourceRecord> findSources() {
		return this.jdbcTemplate.query("SELECT source, content_hash, embedding_model, chunk_count FROM RAG_SOURCE ORDER BY source",
				(rs, rowNum) -> new SourceRecord(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4)));
	}

	Optional<SourceRecord> findSource(String source) {
		return this.jdbcTemplate.query(
				"SELECT source, content_hash, embedding_model, chunk_count FROM RAG_SOURCE WHERE source = ?",
				(rs, rowNum) -> new SourceRecord(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4)), source)
			.stream()
			.findFirst();
	}

	void saveSource(String source, String contentHash, String embeddingModel, int chunkCount) {
		int updated = this.jdbcTemplate.update("""
				UPDATE RAG_SOURCE
				SET content_hash = ?, embedding_model = ?, chunk_count = ?, updated_at = CURRENT_TIMESTAMP
				WHERE source = ?
				""", contentHash, embeddingModel, chunkCount, source);
		if (updated == 0) {
			this.jdbcTemplate.update("""
					INSERT INTO RAG_SOURCE (source, content_hash, embedding_model, chunk_count, updated_at)
					VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
					""", source, contentHash, embeddingModel, chunkCount);
		}
	}

	void deleteAllSources() {
		this.jdbcTemplate.update("DELETE FROM RAG_SOURCE");
	}

	record IndexLock(String embeddingModel, int embeddingDimensions) {
	}

	record SourceRecord(String source, String contentHash, String embeddingModel, int chunkCount) {
	}

}
