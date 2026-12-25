package com.springai.chat.controller;

import com.springai.chat.dto.UploadResult;
import com.springai.chat.service.DocumentService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DocumentController.class)
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DocumentService documentService;

    @Test
    void shouldUploadPdfSuccessfully() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "sample pdf content".getBytes()
        );

        UploadResult uploadResult = new UploadResult(
                "7ff8e7d9-2e36-4a78-8290-7d4c7a278b80",
                2,
                "PDF uploaded and indexed successfully"
        );

        when(documentService.uploadPdf(file))
                .thenReturn(uploadResult);

        mockMvc.perform(multipart("/api/documents/upload")
                .file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentId")
                        .value(uploadResult.documentId()))
                .andExpect(jsonPath("$.chunks").value(2))
                .andExpect(jsonPath("$.message")
                        .value("PDF uploaded and indexed successfully"));

        verify(documentService).uploadPdf(file);
    }

    @Test
    void shouldRejectEmptyFile() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                new byte[0]
        );

        mockMvc.perform(multipart("/api/documents/upload")
                .file(file))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(documentService);
    }

    @Test
    void shouldRejectNonPdfFile() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                MediaType.TEXT_PLAIN_VALUE,
                "hello".getBytes()
        );

        mockMvc.perform(multipart("/api/documents/upload")
                .file(file))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(documentService);
    }
}