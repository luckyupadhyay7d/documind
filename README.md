# Spring AI PDF Chat — React integration

## Frontend features
- PDF upload to `POST /api/documents/upload` using multipart field `file`
- Chat to `POST /api/chat` using `{ "message": "...", "conversationId": "..." }`
- Keeps a conversation ID in browser session storage
- Loading, upload, validation and API error states
- Responsive UI

## Run the frontend
Requirements: Node.js 18+.

```bash
cd frontend
npm install
cp .env.example .env
npm run dev
```

Open http://localhost:5173. The backend is expected at http://localhost:8080.

To change the backend URL, edit `VITE_API_BASE_URL` in `frontend/.env`.

## Backend integration steps
1. Copy the Java files in `backend-patches/` into the matching package folders under `src/main/java/com/springai/chat/`.
2. Ensure `CorsConfig.java` is in the `com.springai.chat.config` package.
3. Keep your `application.properties` API key as an environment variable reference. Never commit an actual key.
4. Run backend tests and start Spring Boot.
5. Run the React frontend and test PDF upload followed by a question.

## Important current limitations
- The UI does not show a list of previously uploaded PDFs because the backend currently has no list-documents endpoint.
- `SimpleVectorStore` is in-memory. Uploaded PDF vectors are lost when the backend restarts.
- There is no document deletion, user authentication, or per-user vector isolation yet.
- Scanned/image-only PDFs may require OCR; this implementation reports empty extracted content rather than silently indexing nothing.
- The frontend has a 10 MB client-side file limit; the backend patch enforces the same limit. Configure Spring multipart limits if you later raise it.

## Interview explanation
This application demonstrates a Retrieval-Augmented Generation flow:
1. Upload a PDF.
2. `PagePdfDocumentReader` extracts page documents.
3. `TokenTextSplitter` creates smaller chunks.
4. Spring AI's `VectorStore` stores embeddings for similarity search.
5. `QuestionAnswerAdvisor` retrieves relevant chunks for a user query.
6. Gemini generates an answer using the retrieved context.
7. `SessionAdvisors.session(conversationId)` maintains conversation history.

Do not describe the current SimpleVectorStore as persistent storage. A production improvement is a persistent vector database such as PostgreSQL with pgvector, plus metadata and document lifecycle management.
