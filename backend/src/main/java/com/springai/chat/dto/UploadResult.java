package com.springai.chat.dto;

public record UploadResult(
        String documentId,
        int chunks,
        String message
) {
}
