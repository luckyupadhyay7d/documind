package com.springai.chat.service;

import com.springai.chat.dto.UploadResult;

import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class DocumentServiceTest {

    @Test
    void shouldUploadPdfAndAddChunksToVectorStore()
            throws IOException {

        VectorStore vectorStore = mock(VectorStore.class);

        DocumentService documentService =
                new DocumentService(vectorStore);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                createMinimalPdf()
        );

        UploadResult result = documentService.uploadPdf(file);

        assertNotNull(result);
        assertNotNull(result.documentId());

        assertDoesNotThrow(
                () -> UUID.fromString(result.documentId())
        );

        assertTrue(result.chunks() > 0);

        assertEquals(
                "PDF uploaded and indexed successfully",
                result.message()
        );

        verify(vectorStore, times(1)).add(anyList());
    }

    private byte[] createMinimalPdf() {

        String pdf = """
                %PDF-1.4
                1 0 obj
                << /Type /Catalog /Pages 2 0 R >>
                endobj
                2 0 obj
                << /Type /Pages /Kids [3 0 R] /Count 1 >>
                endobj
                3 0 obj
                << /Type /Page /Parent 2 0 R /MediaBox [0 0 300 300]
                   /Resources << /Font << /F1 4 0 R >> >>
                   /Contents 5 0 R >>
                endobj
                4 0 obj
                << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>
                endobj
                5 0 obj
                << /Length 50 >>
                stream
                BT /F1 12 Tf 30 200 Td
                (Spring AI PDF testing sample) Tj ET
                endstream
                endobj
                trailer
                << /Root 1 0 R >>
                %%EOF
                """;

        return pdf.getBytes(
                java.nio.charset.StandardCharsets.ISO_8859_1
        );
    }
}