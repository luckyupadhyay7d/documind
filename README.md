# DocuMind – AI-Powered PDF Question Answering System

DocuMind is a full-stack AI-powered PDF question-answering application built using React, Java Spring Boot and Spring AI.

It allows users to upload PDF documents and ask questions in natural language. The application uses Retrieval-Augmented Generation (RAG) to retrieve relevant information from uploaded documents and generate context-aware answers.

DocuMind also supports a hybrid answering approach: when relevant information is available in the uploaded PDF, the AI answers using that context. When the PDF does not contain relevant information, the AI can provide a general-knowledge answer and clearly indicate that it is not verified by the uploaded document.

## Key Features

- PDF upload with validation.
- PDF text extraction and document chunking.
- Vector embeddings using Google Gemini Embeddings.
- Similarity-based document retrieval.
- Document-specific retrieval using metadata filtering.
- Redis caching for retrieved PDF context.
- Conversational session memory using Spring AI JDBC session management.
- Hybrid RAG: PDF-grounded answers and general-knowledge fallback.
- Support for NVIDIA Nemotron and Google Gemini chat models through Spring profiles.
- REST API integration with React.
- API validation and centralized exception handling.
- Responsive frontend with loading and error states.

## Technology Stack

### Backend
- Java 21
- Spring Boot
- Spring AI
- Spring Web
- Spring Data Redis
- H2 Database
- Maven

### AI and RAG
- NVIDIA Nemotron – Chat Model
- Google Gemini – Alternative Chat Model
- Google Gemini Embeddings
- Spring AI VectorStore
- PagePdfDocumentReader
- TokenTextSplitter

### Frontend
- React 18
- JavaScript
- Vite
- CSS
- Fetch API

### Caching and Storage
- Redis – Retrieved-context caching
- H2 – In-memory JDBC session storage
- SimpleVectorStore – In-memory vector storage

## System Architecture

```text
                    USER
                      |
                      v
                REACT FRONTEND
                      |
             --------------------
             |                  |
             v                  v
          PDF UPLOAD         CHAT QUERY
             |                  |
             v                  v
                 SPRING BOOT
                  REST APIs
                      |
          --------------------------
          |                        |
          v                        v
    DOCUMENT SERVICE           CHAT SERVICE
          |                        |
          v                        v
   PDF TEXT EXTRACTION       REDIS CACHE CHECK
          |                        |
          v                 ----------------
    TOKEN TEXT SPLITTER      |              |
          |                CACHE HIT     CACHE MISS
          v                  |              |
   GEMINI EMBEDDINGS          |              v
          |                  |       VECTOR SIMILARITY
          v                  |          SEARCH
     VECTOR STORE             |              |
          |                  |              |
          |                  -----------    |
          |                            |    |
          |                            v    v
          |                       RETRIEVED CONTEXT
          |                            |
          |                            v
          |                     CHAT MODEL
          |                   NVIDIA / GEMINI
          |                            |
          |                            v
          |                     HYBRID RAG PROMPT
          |                            |
          |                            v
          |                     GENERATED ANSWER
          |                            |
          -----------------------------|
                                       |
                                       v
                                REACT FRONTEND
```

## How RAG Works in DocuMind

1. The user uploads a PDF through the React frontend.
2. Spring Boot receives the PDF through the document upload API.
3. `PagePdfDocumentReader` extracts text and creates page-level documents.
4. `TokenTextSplitter` splits the extracted content into smaller chunks.
5. Google Gemini Embeddings generates vector embeddings for the chunks.
6. The embeddings and document metadata are stored in Spring AI `SimpleVectorStore`.
7. The user submits a question through the chat API.
8. The backend checks Redis for previously retrieved context using a document-specific question cache key.
9. On a cache miss, the backend performs vector similarity search with a document ID metadata filter.
10. Retrieved context is passed to the configured chat model along with the question.
11. The hybrid RAG prompt instructs the model to answer using PDF context when relevant and otherwise provide a clearly labelled general-knowledge answer.
12. The generated answer and conversation ID are returned to the frontend.

## Hybrid RAG Answering Strategy

DocuMind supports two answering paths.

### 1. PDF-Grounded Answer

When relevant information is available in the uploaded PDF:

- Retrieve relevant document chunks.
- Pass the retrieved context to the AI model.
- Generate an answer grounded in the uploaded document.

Example response prefix:

`Based on your uploaded PDF:`

### 2. General-Knowledge Fallback

When the uploaded PDF does not contain relevant information:

- The model can answer using its general knowledge.
- The answer is clearly labelled as not verified by the uploaded PDF.

Example response prefix:

`General knowledge (not verified by your PDF):`

**Note:** General-knowledge fallback uses the configured AI model's knowledge. It does not perform a live internet search.

## Redis Caching

Redis is used to cache retrieved PDF context rather than the final AI-generated answer.

The cache key is based on:

- Document ID
- Normalized question
- SHA-256 question hash

The configured cache TTL is 30 minutes.

This helps avoid repeating the same vector retrieval operation for repeated questions about the same document.

If Redis is unavailable, the application falls back to vector retrieval instead of depending entirely on the cache.

## Conversation Memory

Spring AI JDBC session management maintains conversation history.

The session key combines the document ID and conversation ID, keeping conversation context associated with the relevant uploaded document.

The current H2 configuration is in-memory, so session data does not survive a backend restart.

## API Endpoints

### Upload PDF

`POST /api/documents/upload`

Content-Type: `multipart/form-data`

Request field:

- `file` – PDF document.

### Ask a Question

`POST /api/chat`

Content-Type: `application/json`

Example request:

```json
{
  "message": "Summarize the uploaded document",
  "conversationId": "optional-conversation-id",
  "documentId": "uploaded-document-id"
}
```

Example response structure:

```json
{
  "conversationId": "conversation-id",
  "answer": "Based on your uploaded PDF: ..."
}
```

## Project Structure

```text
documind/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/springai/chat/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── exception/
│   │   │   │   ├── service/
│   │   │   │   └── SpringAiChatApplication.java
│   │   │   └── resources/
│   │   │       ├── application.properties
│   │   │       ├── application-nvidia.properties
│   │   │       └── application-gemini.properties
│   │   └── test/
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── frontend/
│   ├── src/
│   │   ├── App.jsx
│   │   ├── main.jsx
│   │   └── styles.css
│   ├── package.json
│   ├── package-lock.json
│   └── vite.config.js
│
├── .gitignore
└── README.md
```

## Prerequisites

- Java 21
- Node.js 18+
- Maven or the included Maven Wrapper
- Redis running locally
- Google Gemini API key
- NVIDIA API key if using NVIDIA chat provider

## Environment Variables

Configure API keys as environment variables. Never commit actual API keys to GitHub.

For Git Bash:

```bash
export GEMINI_API_KEY="your_gemini_api_key"
export NVIDIA_API_KEY="your_nvidia_api_key"
```

Gemini API key is used for embeddings. The selected chat provider depends on the active Spring profile.

## Run the Backend

Open Git Bash:

```bash
cd