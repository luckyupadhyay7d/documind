import { useEffect, useRef, useState } from "react";
import {
  Bot, FileText, UploadCloud, Send, Plus, Trash2, CheckCircle2,
  AlertCircle, LoaderCircle, Sparkles, PanelLeftClose, Paperclip
} from "lucide-react";
import ReactMarkdown from "react-markdown";
import remarkGfm from "remark-gfm";

const API_BASE = (
    import.meta.env.VITE_API_BASE_URL ??
    (import.meta.env.DEV ? "http://localhost:8080" : "")
).replace(/\/$/, "");

const SESSION_KEY = "documind_conversation_id";

async function readResponse(response) {
  const contentType = response.headers.get("content-type") || "";
  const body = contentType.includes("application/json")
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    const message = typeof body === "string"
      ? body
      : body.message || body.error || "Request failed. Please try again.";
    throw new Error(message);
  }
  return body;
}

function newConversationId() {
  if (typeof globalThis.crypto?.randomUUID === "function") {
    return globalThis.crypto.randomUUID();
  }

  const bytes = globalThis.crypto.getRandomValues(
    new Uint8Array(16)
  );

  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;

  const hex = Array.from(bytes, byte =>
    byte.toString(16).padStart(2, "0")
  ).join("");

  return [
    hex.slice(0, 8),
    hex.slice(8, 12),
    hex.slice(12, 16),
    hex.slice(16, 20),
    hex.slice(20)
  ].join("-");
}

export default function App() {
  const [conversationId, setConversationId] = useState(
    () => sessionStorage.getItem(SESSION_KEY) || newConversationId()
  );
  const [documentId, setDocumentId] = useState(null);
  const [messages, setMessages] = useState([]);
  const [question, setQuestion] = useState("");
  const [file, setFile] = useState(null);
  const [uploadState, setUploadState] = useState("idle");
  const [uploadMessage, setUploadMessage] = useState("");
  const [chunkCount, setChunkCount] = useState(null);
  const [chatLoading, setChatLoading] = useState(false);
  const [error, setError] = useState("");
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const isProcessing = chatLoading || uploadState === "uploading";
  const fileInputRef = useRef(null);
  const messagesEndRef = useRef(null);
  const textareaRef = useRef(null);

  useEffect(() => {
    sessionStorage.setItem(SESSION_KEY, conversationId);
  }, [conversationId]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, chatLoading]);

  function startNewChat() {
    if (isProcessing) return;

    setConversationId(newConversationId());
    setMessages([]);
    setError("");
    setQuestion("");
  }

  function selectFile(selected) {
    if (isProcessing) return;

    setError("");
    setUploadMessage("");
    setChunkCount(null);

    if (!selected) return;

    if (!selected.name.toLowerCase().endsWith(".pdf")) {
      setError("Please choose a PDF file.");
      return;
    }

    if (selected.size > 10 * 1024 * 1024) {
      setError("File is larger than 10 MB. Please choose a smaller PDF.");
      return;
    }

    setFile(selected);
  }

  async function uploadPdf() {
    if (!file || isProcessing) return;

    setUploadState("uploading");
    setError("");
    setUploadMessage("");

    const data = new FormData();
    data.append("file", file);

    try {
      const response = await fetch(`${API_BASE}/api/documents/upload`, {
        method: "POST",
        body: data
      });

      const result = await readResponse(response);

      if (!result.documentId) {
        throw new Error("Document ID was not returned by backend.");
      }

      // Store the newly uploaded PDF ID
      setDocumentId(result.documentId);

      // Start a fresh conversation for this PDF
      setConversationId(newConversationId());

      // Remove previous PDF conversation messages
      setMessages([
        {
          id: newConversationId(),
          role: "assistant",
          content: `Your PDF is ready. I indexed ${result.chunks ?? "the extracted"} text chunks. Ask me anything about its content.`
        }
      ]);

      setUploadState("success");
      setUploadMessage(result.message || "PDF uploaded and indexed.");
      setChunkCount(result.chunks ?? null);

    } catch (err) {
      setUploadState("error");
      setError(err.message || "Unable to upload PDF.");
    }
  }

  async function sendMessage(event) {
    event?.preventDefault();

    const text = question.trim();

    if (!text || isProcessing) return;

    if (!documentId) {
      setError("Please upload a PDF before asking questions.");
      return;
    }

    setError("");

    setMessages(prev => [
      ...prev,
      {
        id: newConversationId(),
        role: "user",
        content: text
      }
    ]);

    setQuestion("");
    setChatLoading(true);

    try {
      const response = await fetch(`${API_BASE}/api/chat`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          message: text,
          conversationId,
          documentId
        })
      });

      const result = await readResponse(response);

      if (result.conversationId && result.conversationId !== conversationId) {
        setConversationId(result.conversationId);
      }

      setMessages(prev => [
        ...prev,
        {
          id: newConversationId(),
          role: "assistant",
          content: result.answer || "The assistant returned an empty response."
        }
      ]);

    } catch (err) {
      setError(err.message || "Unable to get an answer.");

      setMessages(prev => [
        ...prev,
        {
          id: newConversationId(),
          role: "assistant",
          content: "I couldn't complete that request. Please check the backend and try again.",
          failed: true
        }
      ]);

    } finally {
      setChatLoading(false);
      textareaRef.current?.focus();
    }
  }

  return (
    <div className="app-shell">
      {sidebarOpen && <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark"><Sparkles size={19} /></div>
          <span>documind</span>
          <span className="brand-tag">AI</span>
        </div>
        <button
          className="new-chat"
          onClick={startNewChat}
          disabled={isProcessing}
        >
          <Plus size={17} /> New conversation
        </button>
        <div className="side-label">WORKSPACE</div>
        <div className="workspace-card">
          <div className="workspace-icon"><FileText size={17} /></div>
          <div><strong>PDF knowledge chat</strong><small>Ask questions from documents</small></div>
        </div>
        <div className="sidebar-bottom">
          <div className="status-dot" />
          <span>Connected to local API</span>
          <button className="icon-button subtle" title="Collapse sidebar" onClick={() => setSidebarOpen(false)}><PanelLeftClose size={17} /></button>
        </div>
      </aside>}

      <main className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            {!sidebarOpen && <button className="icon-button" onClick={() => setSidebarOpen(true)} title="Open sidebar"><PanelLeftClose size={18} /></button>}
            <div><div className="page-title">PDF Assistant</div><div className="page-subtitle">Your documents, understood</div></div>
          </div>
          <div className="topbar-right"><span className="model-pill"><span /> AI · Spring AI</span></div>
        </header>

        <div className="content-wrap">
          <section className="intro">
            <div className="eyebrow"><Sparkles size={14} /> DOCUMENT INTELLIGENCE</div>
            <h1>Chat with your <span>documents.</span></h1>
            <p>Upload a PDF, ask questions, and get answers grounded in its content.</p>
          </section>

          <section className="upload-card">
            <div className="upload-heading">
              <div className="upload-icon"><UploadCloud size={20} /></div>
              <div><h2>Knowledge source</h2><p>Add a PDF to give your assistant context</p></div>
              <span className="step-label">STEP 01</span>
            </div>
            <div className={`dropzone ${file ? "has-file" : ""}`} onClick={() => {
              if (!isProcessing) {
                fileInputRef.current?.click();
              }
            }} onDragOver={e => e.preventDefault()} onDrop={e => { e.preventDefault(); selectFile(e.dataTransfer.files?.[0]); }}>
              <input
                ref={fileInputRef}
                type="file"
                accept="application/pdf,.pdf"
                hidden
                disabled={isProcessing}
                onChange={e => selectFile(e.target.files?.[0])}
              />
              <div className="drop-icon"><Paperclip size={20} /></div>
              <div className="drop-copy">
                <strong>{file ? file.name : "Choose a PDF or drag it here"}</strong>
                <span>{file ? `${(file.size / 1024 / 1024).toFixed(2)} MB · PDF document` : "PDF format · Maximum 10 MB"}</span>
              </div>
              <button
                type="button"
                className="browse-button"
                disabled={isProcessing}
                onClick={e => {
                  e.stopPropagation();
                  fileInputRef.current?.click();
                }}
              >
                Browse files
              </button>
            </div>
            <div className="upload-footer">
              <div className="upload-feedback">
                {uploadState === "success" ? <><CheckCircle2 size={15} className="success-text" /> {uploadMessage} {chunkCount !== null && <span>({chunkCount} chunks)</span>}</> :
                  uploadState === "uploading" ? <><LoaderCircle size={15} className="spin" /> Extracting, chunking & indexing PDF…</> :
                    <span className="muted">Your file is processed by the Spring AI backend.</span>}
              </div>
              <button className="primary-button upload-button" disabled={!file || isProcessing} onClick={uploadPdf}>
                {uploadState === "uploading" ? <LoaderCircle size={16} className="spin" /> : <UploadCloud size={16} />}
                {uploadState === "uploading" ? "Uploading…" : uploadState === "success" ? "Upload another" : "Upload PDF"}
              </button>
            </div>
          </section>

          <section className="chat-card">
            <div className="chat-heading">
              <div className="chat-heading-left"><div className="bot-icon"><Bot size={19} /></div><div><h2>Conversation</h2><p>Ask anything about your PDF</p></div></div>
              <span className="step-label">STEP 02</span>
            </div>
            <div className="messages">
              {messages.length === 0 ? <div className="empty-state">
                <div className="empty-art"><Bot size={27} /></div>
                <h3>What would you like to know?</h3>
                <p>Start by uploading a PDF, then ask a question in your own words.</p>
                <div className="suggestions">
                  {["Summarise this document", "What are the key points?", "Explain the main concepts"].map(s => <button key={s} onClick={() => setQuestion(s)}>{s}</button>)}
                </div>
              </div> : messages.map(message => <div className={`message-row ${message.role}`} key={message.id}>
                <div className={`message-avatar ${message.role}`}>{message.role === "assistant" ? <Bot size={16} /> : "Y"}</div>
                <div className={`message-bubble ${message.failed ? "failed" : ""}`}>
                  <div className="message-author">{message.role === "assistant" ? "DocuMind" : "You"}</div>
                  <div
                    className={`message-content ${message.role === "assistant" ? "markdown-content" : ""
                      }`}
                  >
                    {message.role === "assistant" ? (
                      <ReactMarkdown
                        remarkPlugins={[remarkGfm]}
                        skipHtml
                        components={{ img: () => null }}
                      >
                        {message.content}
                      </ReactMarkdown>
                    ) : (
                      message.content
                    )}
                  </div>
                </div>
              </div>)}
              {chatLoading && <div className="message-row assistant"><div className="message-avatar assistant"><Bot size={16} /></div><div className="typing"><span /><span /><span /></div></div>}
              <div ref={messagesEndRef} />
            </div>
            {error && <div className="error-banner"><AlertCircle size={15} /> {error}</div>}
            <form className="composer" onSubmit={sendMessage}>
              <textarea
                ref={textareaRef}
                value={question}
                onChange={(e) => setQuestion(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Enter" && !e.shiftKey) {
                    e.preventDefault();
                    sendMessage();
                  }
                }}
                placeholder={
                  documentId
                    ? "Ask a question about your document…"
                    : "Upload a PDF first to start chatting…"
                }
                rows={1}
                disabled={!documentId || isProcessing}
              />

              <button
                className="send-button"
                type="submit"
                disabled={!question.trim() || !documentId || isProcessing}
                aria-label="Send message"
              >
                {chatLoading ? (
                  <LoaderCircle size={17} className="spin" />
                ) : (
                  <Send size={17} />
                )}
              </button>
            </form>
            <div className="composer-note">AI can make mistakes. Verify important information against your source document.</div>
          </section>
          <footer className="footer">

            <span>
              Built with React + Spring Boot + Spring AI
            </span>

            <button
              onClick={startNewChat}
              disabled={isProcessing}
            >
              <Trash2 size={13} /> Clear conversation
            </button>

          </footer>
        </div>
      </main>
    </div>
  );
}
