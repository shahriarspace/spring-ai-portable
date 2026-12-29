package com.shahriarrobbani.springai.rag;

import java.util.List;

public record RagAnswer(String answer, List<RagCitation> citations) {
}
