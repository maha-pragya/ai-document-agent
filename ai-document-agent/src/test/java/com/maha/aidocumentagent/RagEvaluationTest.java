package com.maha.aidocumentagent;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RagEvaluationTest {

    @Autowired
    private ChatModel chatModel;

    @Autowired
    private VectorStore vectorStore;

    @Test
    void evaluateRagRelevancyAndFactuality() {
        ChatClient ragClient = ChatClient.builder(chatModel)
                .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore).build())
                .build();

        ChatClient.Builder judgeBuilder = ChatClient.builder(chatModel);
        RelevancyEvaluator relevancyEvaluator = RelevancyEvaluator.builder().chatClientBuilder(judgeBuilder).build();
        FactCheckingEvaluator factCheckingEvaluator = FactCheckingEvaluator.builder(judgeBuilder).build();

        List<String> questions = List.of(
                "How many days do new backend engineers have to complete security training?",
                "What is our refund policy?"
        );

        int passed = 0;
        long totalLatencyMs = 0;

        for (String question : questions) {
            long start = System.currentTimeMillis();
            var chatClientResponse = ragClient.prompt()
                    .user(question)
                    .call()
                    .chatClientResponse();
            long latencyMs = System.currentTimeMillis() - start;
            totalLatencyMs += latencyMs;

            ChatResponse response = chatClientResponse.chatResponse();
            String answer = response.getResult().getOutput().getText();

            @SuppressWarnings("unchecked")
            List<Document> retrievedDocs = (List<Document>) chatClientResponse.context()
                    .getOrDefault(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS, List.of());

            EvaluationRequest evalRequest = new EvaluationRequest(question, retrievedDocs, answer);
            EvaluationResponse relevancy = relevancyEvaluator.evaluate(evalRequest);
            EvaluationResponse factual = factCheckingEvaluator.evaluate(evalRequest);

            System.out.printf("Q: %s%nA: %s%nRelevancy: %s | FactCheck: %s | Latency: %d ms%n---%n",
                    question, answer, relevancy.isPass(), factual.isPass(), latencyMs);

            if (relevancy.isPass() && factual.isPass()) {
                passed++;
            }
        }

        double passRate = (passed * 100.0) / questions.size();
        long avgLatencyMs = totalLatencyMs / questions.size();
        System.out.printf("Summary -> Pass Rate: %.1f%% (%d/%d) | Avg Latency: %d ms%n",
                passRate, passed, questions.size(), avgLatencyMs);

        assertTrue(passed == questions.size(), "One or more RAG evaluation checks failed.");
    }
}