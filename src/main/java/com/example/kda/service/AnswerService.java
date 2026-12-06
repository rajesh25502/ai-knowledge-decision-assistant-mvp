
package com.example.kda.service;

import com.example.kda.model.Organization;
import com.example.kda.repo.OrganizationRepository;

import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnswerService
{

 private final OrganizationRepository orgs;
 private final VectorSearchService vectorSearch;
 private final DecisionEngine decisions;

 @Value("${app.openai.api-key:}")
 private String apiKey;

 @Value("${app.openai.model:gpt-4o-mini}")
 private String model;

 public AnswerService(OrganizationRepository orgs, VectorSearchService vectorSearch,
                      DecisionEngine decisions) {
  this.orgs = orgs;
  this.vectorSearch = vectorSearch;
  this.decisions = decisions;
 }

 public Map<String, Object> ask(String token, String question) {
  if (question == null || question.isBlank())
  {
   throw new IllegalArgumentException("Question cannot be empty");
  }

  Organization org = orgs.findByAssistantToken(token)
          .orElseThrow(() -> new IllegalArgumentException("Invalid assistant token"));

  // Semantic search restricted to this organization.
  List<Document> hits = vectorSearch.search(org.getId(), question);

  if (hits.isEmpty()) {
   return Map.of(
           "answer", "I couldn't find relevant information in this organization's knowledge " +
                   "base. I don't want to guess. Please contact the organization for confirmation.",
           "status", "NOT_FOUND",
           "sources", List.of());
  }

  String evidence = hits.stream().map(document -> {
      Map<String, Object> metadata = document.getMetadata();
      String documentName = String.valueOf(metadata.get("documentName"));
      Object page = metadata.get("pageNumber");
        return "[" + documentName + " — Page " + page + "] " + document.getText();
  }).collect(Collectors.joining("\n\n"));

  Map<String, Object> decision = decisions.evaluate(question, evidence);

  String answer = generate(question, evidence, decision);

  List<Map<String, Object>> refs = hits.stream().map(document -> {
      Map<String, Object> metadata = document.getMetadata();
      Map<String, Object> source = new HashMap<>();
      source.put("document", metadata.get("documentName"));
      source.put("page", metadata.get("pageNumber"));

      return source;
  }).distinct().toList();

  return Map.of("answer", answer, "status", "ANSWERED",
          "decisions", decision, "sources", refs);
 }

 private String generate(String question, String evidence, Map<String, Object> decision) {

  if (apiKey == null || apiKey.isBlank())
  {
   return "Relevant knowledge was found. Configure OPENAI_API_KEY to enable " +
           "natural-language synthesis.\n\nEvidence:\n" + evidence.substring(
                   0, Math.min(2500, evidence.length()));
  }
  try {
   Map<String, Object> body = Map.of("model", model,
           "messages", List.of(
                   Map.of(
                           "role", "system",
                           "content", "Answer only from supplied evidence. " +
                                   "If evidence is insufficient, say so. " +
                                   "Cite sources exactly as [filename — Page N]. " +
                                   "Do not invent policy thresholds. " +
                                   "Structured decision output: " + decision
                   ),
                   Map.of(
                           "role", "user",
                           "content",
                           "Question: " + question +
                                   "\nEvidence:\n" + evidence
                   )
           ),
           "temperature", 0.1
   );

   Map<?, ?> response = RestClient.create()
           .post()
           .uri("https://api.openai.com/v1/chat/completions")
           .header(
                   "Authorization",
                   "Bearer " + apiKey)
           .contentType(MediaType.APPLICATION_JSON)
           .body(body)
           .retrieve()
           .body(Map.class);

   if (response == null) {
    throw new IllegalStateException("Empty response from OpenAI");
   }

   List<?> choices = (List<?>) response.get("choices");

   if (choices == null || choices.isEmpty()) {
    throw new IllegalStateException("No answer returned by OpenAI");
   }

   Map<?, ?> choice = (Map<?, ?>) choices.get(0);

   Map<?, ?> message = (Map<?, ?>) choice.get("message");

   return String.valueOf(message.get("content"));

  }
  catch (Exception ex) {
   // Log the error rather than silently hiding it.
   ex.printStackTrace();

   return "The answer service is temporarily unavailable. Retrieved evidence: " +
           evidence.substring(0, Math.min(1500, evidence.length()));
  }
 }
}
