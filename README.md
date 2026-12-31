# DocuMind – AI-Powered PDF Question Answering System

**Live demo:** [Open DocuMind](http://130.210.43.243/)

> This is a personal portfolio demo served over HTTP. Use sample or non-sensitive PDFs only. Availability depends on the cloud instance and external AI services.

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
- Spring Boot 4.2.0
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

### Cloud and DevOps

- Oracle Cloud Infrastructure (OCI) – Ubuntu compute instance
- Nginx – static frontend hosting and API reverse proxy
- Linux systemd – backend service lifecycle management
- GitHub Actions – independent frontend and backend CI/CD workflows
- SSH, SCP and rsync – automated remote deployment
- Spring Boot Actuator – local health monitoring and readiness/liveness probes

## System Architecture

```mermaid
flowchart TD
    U[User] --> UI[React / Vite frontend]
    UI -->|PDF upload| D[Spring Boot document API]
    UI -->|Question| C[Spring Boot chat API]
    D --> P[PDF text extraction]
    P --> T[Token-based chunking]
    T --> E[Google Gemini Embeddings]
    E --> V[(SimpleVectorStore)]
    C --> R{Redis context cache}
    R -->|Hit| CT[Retrieved context]
    R -->|Miss or unavailable| S[Document-filtered similarity search]
    S --> V
    S --> CT
    C --> M[(H2 JDBC conversation memory)]
    CT --> H[Hybrid RAG prompt]
    M --> H
    H --> L[NVIDIA Nemotron or Google Gemini]
    L --> A[Generated answer]
    A --> UI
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
├── .github/
│   └── workflows/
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

## Run Locally

### 1. Start the backend

Make sure Redis is running and the required API keys are available in your terminal session. From the repository root, using Git Bash:

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=nvidia
```

For the Gemini chat profile, replace `nvidia` with `gemini`. Gemini credentials are still required for the embedding model.

The backend listens on `http://localhost:8080`.

### 2. Start the frontend

Open a second terminal from the repository root:

```bash
cd frontend
npm ci
npm run dev
```

Open the URL printed by Vite. Local API calls default to `http://localhost:8080`. For a custom backend location, set `VITE_API_BASE_URL` in a local frontend environment file.

### 3. Try DocuMind

Upload a sample PDF, ask a question about its content, and then ask a follow-up question in the same conversation. Try a question unrelated to the PDF to see the labelled general-knowledge fallback.

## Cloud Deployment

The application is deployed on an Ubuntu compute instance in Oracle Cloud Infrastructure.

```mermaid
flowchart TD
    U[Browser] --> N[Nginx reverse proxy]
    N -->|Static assets| F[React production build]
    N -->|/api/| B[Spring Boot - port 8080]
    B --> R[(Redis)]
    B --> H[(H2 / in-memory)]
    B --> V[(SimpleVectorStore)]
    B --> AI[External AI providers]
```

- Nginx serves the compiled React assets and proxies API requests to the backend.
- The Spring Boot executable JAR runs as a systemd-managed Linux service.
- Backend runtime credentials are supplied through external environment configuration, not committed to the repository.
- The production React build uses same-origin relative API requests, while development defaults to localhost.
- Nginx is configured for document upload size limits and longer-running AI requests.

## CI/CD with GitHub Actions

Separate frontend and backend workflows automate application delivery on relevant changes to the main branch.

| Backend pipeline | Frontend pipeline |
| --- | --- |
| Maven dependency caching | npm dependency caching |
| Build and configured test execution | Dependency installation and React production build |
| Backup previous JAR | Deploy static assets with rsync |
| Deploy JAR using SCP | Verify frontend availability |
| Restart systemd service and verify deployment | Serve new production build through Nginx |

Both deployment workflows use SSH key-based authentication, SSH host verification, GitHub Actions Secrets and path-based triggers. Deployment concurrency control is configured. Backend rollback logic is configured, but deliberate failure-and-recovery testing remains pending.

```mermaid
flowchart TD
    G[Push to main] --> W{Changed paths}
    W -->|Backend| B[Maven build and tests]
    W -->|Frontend| F[npm production build]
    B --> D[Backup and SCP deployment]
    D --> S[systemd restart and verification]
    F --> R[rsync deployment and HTTP verification]
    S --> O[OCI Ubuntu]
    R --> O
```

## Health Monitoring

Spring Boot Actuator has been added and successfully tested locally:

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/health/liveness
curl http://localhost:8080/actuator/health/readiness
```

A successful overall health response includes `"status": "UP"`. Actuator health endpoints provide application health information; they do not replace functional PDF upload and AI answer testing. Production Actuator verification and integration into the deployment health-check/rollback process remain to be confirmed.

## Testing and Current Limitations

- PDF upload and document-based AI question answering have been tested on the deployed application.
- Both GitHub Actions deployment pipelines have executed successfully.
- `SimpleVectorStore` and H2 are in-memory in the current implementation: uploaded document embeddings and conversation sessions do not survive a backend restart.
- Redis caches retrieved context for 30 minutes; the AI model still generates the answer.
- General-knowledge fallback is explicitly labelled and does not perform a live web search.
- The demo relies on external AI provider availability and quotas; AI outputs may contain errors.
- Use non-sensitive sample files. The current public demo uses HTTP; production HTTPS, further SSH access hardening and full rollback failure testing are future improvements.

---

**Author:** Lucky Upadhyay
