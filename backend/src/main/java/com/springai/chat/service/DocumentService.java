
package com.springai.chat.service;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.springai.chat.dto.UploadResult;

@Service
public class DocumentService {
	
	private static final int MAX_CHUNKS = 20;

	private static final long MAX_TEXT_CHARACTERS = 40_000;

	private static final Logger log =
	        LoggerFactory.getLogger(DocumentService.class);

    private final VectorStore vectorStore;

    public DocumentService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public UploadResult uploadPdf(MultipartFile file) throws IOException {

        String documentId = UUID.randomUUID().toString();

        ByteArrayResource resource =
                new ByteArrayResource(file.getBytes());

        PagePdfDocumentReader pdfReader =
                new PagePdfDocumentReader(resource);

        List<Document> documents = pdfReader.read();

        if (documents == null || documents.isEmpty()) {
            throw new IllegalArgumentException(
                    "No readable text found in PDF. "
                    + "Scanned PDFs may need OCR.");
        }

        documents = documents.stream()
                .filter(document -> document.getText() != null)
                .filter(document -> !document.getText().isBlank())
                .toList();

        if (documents.isEmpty()) {
            throw new IllegalArgumentException(
                    "No readable text found in PDF. "
                    + "Scanned PDFs may need OCR.");
        }

        long totalCharacters = documents.stream()
                .map(Document::getText)
                .mapToLong(String::length)
                .sum();

        if (totalCharacters > MAX_TEXT_CHARACTERS) {
            throw new IllegalArgumentException(
                    "PDF contains too much text. "
                    + "Please upload a smaller document or "
                    + "split it into smaller sections.");
        }

        log.info("Extracted PDF text characters: {}",
                totalCharacters);

        TokenTextSplitter splitter =
                TokenTextSplitter.builder().build();

        List<Document> chunks = splitter.split(documents);

        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "PDF content could not be split into searchable chunks.");
        }
        
        if (chunks.size() > MAX_CHUNKS) {
            throw new IllegalArgumentException(
                    "PDF exceeds the processing limit of "
                    + MAX_CHUNKS
                    + " text chunks. Please upload a smaller PDF.");
        }

        log.info("Generated {} chunks for documentId: {}",
                chunks.size(), documentId);

        // Attach the same document ID to every chunk
        for (Document chunk : chunks) {
            chunk.getMetadata().put("documentId", documentId);
        }

        // Save chunks in vector store
        try {

            vectorStore.add(chunks);

        } catch (RuntimeException ex) {

            log.warn(
                    "Document indexing failed. Cleaning up documentId: {}",
                    documentId
            );

            try {

                List<String> chunkIds = chunks.stream()
                        .map(Document::getId)
                        .toList();

                vectorStore.delete(chunkIds);

            } catch (RuntimeException cleanupException) {

                ex.addSuppressed(cleanupException);

                log.error(
                        "Failed to clean up partially indexed document: {}",
                        documentId,
                        cleanupException
                );
            }

            throw ex;
        }

        return new UploadResult(
                documentId,
                chunks.size(),
                "PDF uploaded and indexed successfully"
        );
    }
}
