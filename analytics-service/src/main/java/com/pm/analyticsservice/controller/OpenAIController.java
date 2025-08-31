package com.pm.analyticsservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/api")
public class OpenAIController {

    // Ai service
    @GetMapping("/openAI/{question}")
    public ResponseEntity<String> openAIModel(@PathVariable String question) {
        try {
            String key = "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"; // Use env variable!
            String endpoint = "https://models.inference.ai.azure.com/chat/completions";

            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + key);

            String escapedQuestion = question.replace("\"", "\\\"").replace("\n", "\\n");
            String requestBody = "{"
                    + "\"model\":\"gpt-5\","
                    + "\"messages\":[{\"role\":\"user\",\"content\":\"" + escapedQuestion + "\"}]"
                    + "}";

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(endpoint, entity, String.class);

            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(response.getBody());
            String content = json.path("choices").get(0).path("message").path("content").asText();

            return ResponseEntity.ok(content);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error: " + e.getMessage());
        }
    }
}
