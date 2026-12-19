package com.maha.aidocumentagent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DocumentAgentController {

    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    public DocumentAgentController(VectorStore vectorStore,
                                   ChatClient.Builder chatClientBuilder,
                                   ToolCallbackProvider mcpTools) {
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                        You are a helpful AI Document Agent.
                        Answer questions using the retrieved document context when relevant.
                        When a question asks about company policies (refund, sla, retention) or needs
                        a support escalation ticket, call the available MCP tools.
                        """)
                .defaultToolCallbacks(mcpTools)
                .build();
    }

    @PostMapping("/documents/ingest")
    public Map<String, Object> ingestDocument(@RequestBody Map<String, String> payload) {
        String title = payload.getOrDefault("title", "untitled.txt");
        String content = payload.getOrDefault("content", "");

        if (content.isBlank()) {
            return Map.of("status", "error", "message", "Content cannot be empty");
        }

        Document doc = new Document(content, Map.of("title", title));
        vectorStore.add(List.of(doc));

        return Map.of(
                "status", "ingested",
                "title", title,
                "length", content.length()
        );
    }

    @GetMapping("/chat")
    public Map<String, String> chat(@RequestParam("q") String question) {
        String answer = chatClient.prompt()
                .advisors(QuestionAnswerAdvisor.builder(vectorStore)
                        .searchRequest(SearchRequest.builder()
                                .topK(3)
                                .similarityThreshold(0.5)
                                .build())
                        .build())
                .user(question)
                .call()
                .content();

        return Map.of("question", question, "answer", answer!=null ? answer : "");
    }
}