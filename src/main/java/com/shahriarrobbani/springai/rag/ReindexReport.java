package com.shahriarrobbani.springai.rag;

public record ReindexReport(int sourcesScanned, int sourcesSkipped, int sourcesReindexed, int chunksWritten) {
}
