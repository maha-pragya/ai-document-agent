package com.maha.mcptoolsserver;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class DocumentTools {

    private static final Map<String, String> POLICY_SUMMARIES = Map.of(
            "refund", "Full refunds are issued within 7 business days if requested within 30 days of purchase.",
            "sla", "Standard support response time is 4 business hours; critical outages receive a 30-minute response.",
            "retention", "Customer documents are retained for 90 days after account closure unless deletion is requested earlier."
    );

    @Tool(description = "Look up official company policy summaries by topic (e.g., refund, sla, retention).")
    public String lookupPolicy(
            @ToolParam(description = "Policy topic keyword such as refund, sla, or retention") String topic) {
        String key = topic.trim().toLowerCase();
        return POLICY_SUMMARIES.getOrDefault(
                key,
                "No policy found for topic '" + topic + "'. Available topics: " + POLICY_SUMMARIES.keySet()
        );
    }

    @Tool(description = "Create a support escalation ticket reference for an unresolved document question.")
    public Map<String, Object> createEscalationTicket(
            @ToolParam(description = "Short summary of the issue") String summary,
            @ToolParam(description = "Priority level: LOW, MEDIUM, or HIGH") String priority) {
        String ticketId = "DOC-" + (Instant.now().getEpochSecond() % 100000);
        return Map.of(
                "ticketId", ticketId,
                "summary", summary,
                "priority", priority.toUpperCase(),
                "status", "OPEN",
                "createdAt", Instant.now().toString()
        );
    }

    @Tool(description = "List all supported document policy topics.")
    public List<String> listPolicyTopics() {
        return List.copyOf(POLICY_SUMMARIES.keySet());
    }
}