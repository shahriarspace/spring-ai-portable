package com.shahriarrobbani.springai.rag;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
class RagController {

	private final RagIngestionService ingestionService;

	private final RagAnswerService answerService;

	@PostMapping("/reindex")
	ReindexReport reindex(@RequestParam(defaultValue = "false") boolean force) {
		return this.ingestionService.reindex(force);
	}

	@PostMapping("/answer")
	RagAnswer answer(@Valid @RequestBody RagQuestion question) {
		return this.answerService.answer(question);
	}

}
