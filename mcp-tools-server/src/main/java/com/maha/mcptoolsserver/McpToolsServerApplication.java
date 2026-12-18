package com.maha.mcptoolsserver;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class McpToolsServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpToolsServerApplication.class, args);
    }

    @Bean
    public ToolCallbackProvider documentToolCallbacks(DocumentTools documentTools){
        return MethodToolCallbackProvider.builder()
                .toolObjects(documentTools)
                .build();
    }

}
