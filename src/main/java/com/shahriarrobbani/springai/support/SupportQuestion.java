package com.shahriarrobbani.springai.support;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupportQuestion(@NotBlank @Size(max = 2000) String question) {
}
