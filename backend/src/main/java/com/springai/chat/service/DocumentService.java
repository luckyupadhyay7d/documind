
package com.springai.chat.service;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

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
                    "No readable text found in PDF. Scanned PDFs may need OCR.");
        }

        TokenTextSplitter splitter =
                TokenTextSplitter.builder().build();

        List<Document> chunks = splitter.split(documents);

        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "PDF content could not be split into searchable chunks.");
        }

        // Attach the same document ID to every chunk
        for (Document chunk : chunks) {
            chunk.getMetadata().put("documentId", documentId);
        }

        // Save chunks in vector store
        vectorStore.add(chunks);

        return new UploadResult(
                documentId,
                chunks.size(),
                "PDF uploaded and indexed successfully"
        );
    }
}
