package com.example.kda.service;
import com.example.kda.model.*; import com.example.kda.repo.*; import org.springframework.beans.factory.annotation.Value; import org.springframework.http.*; import org.springframework.stereotype.Service; import org.springframework.web.client.RestClient; import java.util.*; import java.util.stream.*;
@Service public class AnswerService
{
 private final OrganizationRepository orgs;
 private final KnowledgeChunkRepository chunks;
 private final DecisionEngine decisions;
 @Value("${app.openai.api-key:}")
 private String apiKey;
 @Value("${app.openai.model:gpt-4o-mini}")
 private String model;
 public AnswerService(OrganizationRepository o,KnowledgeChunkRepository c,DecisionEngine d)
 {
  orgs=o;
  chunks=c;
  decisions=d;
 }
 public Map<String,Object> ask(String token,String question)
 {
  if(question==null||question.isBlank())
   throw new IllegalArgumentException("Question cannot be empty");
  Organization org=orgs.findByAssistantToken(token)
          .orElseThrow(()->new IllegalArgumentException("Invalid assistant token"));

  List<KnowledgeChunk> all=chunks.findByOrganizationId(org.getId());
  Set<String> terms=Arrays.stream(question.toLowerCase()
          .split("\\W+")).filter(x->x.length()>2).collect(Collectors.toSet());

  List<KnowledgeChunk> hits=all.stream()
          .map(c->Map.entry(c,Arrays.stream(c.getContent().toLowerCase()
                  .split("\\W+")).filter(terms::contains).count()))
          .filter(e->e.getValue()>0)
          .sorted(Map.Entry.<KnowledgeChunk,Long>comparingByValue().reversed())
          .limit(6)
          .map(Map.Entry::getKey)
          .toList();
  if(hits.isEmpty())
   return Map.of("answer","I couldn't find relevant information " +
           "in this organization's knowledge base. I don't want to guess." +
           " Please contact the organization for confirmation.","status","NOT_FOUND","sources",List.of());

  String evidence=hits.stream()
          .map(c->"["+c.getDocumentName()+" — Page "+c.getPageNumber()+"] "+c.getContent())
          .collect(Collectors.joining("\n"));
  Map<String,Object> decision=decisions.evaluate(question,evidence);
  String answer=generate(question,evidence,decision);

  List<Map<String,Object>> refs=hits.stream()
          .map(c->Map.<String,Object>of("document",c.getDocumentName(),"page",c.getPageNumber()))
          .distinct()
          .toList();
  return Map.of("answer",answer,"status","ANSWERED","decisions",decision,"sources",refs);
 }
 private String generate(String q,String evidence,Map<String,Object> decision)
 {
  if(apiKey.isBlank())return "Relevant knowledge was found. Configure OPENAI_API_KEY " +
          "to enable natural-language synthesis.\n\nEvidence:\n"+evidence.substring(0,Math.min(2500,evidence.length()));
  try{
   Map<String,Object> body=Map.of("model",model,"messages",List.of(Map.of("role","system","content","Answer only from supplied evidence. " +
           "If evidence is insufficient, say so. Cite sources exactly as [filename — Page N]. Do not invent policy thresholds. " +
           "Structured decision output: "+decision),Map.of("role","user","content","Question: "+q+"\nEvidence:\n"+evidence)),"temperature",0.1);
   Map<?,?> response=RestClient.create().post()
           .uri("https://api.openai.com/v1/chat/completions")
           .header("Authorization","Bearer "+apiKey)
           .contentType(MediaType.APPLICATION_JSON)
           .body(body)
           .retrieve()
           .body(Map.class);

   List<?> choices=(List<?>)response.get("choices");
   Map<?,?> choice=(Map<?,?>)choices.get(0);
   Map<?,?> message=(Map<?,?>)choice.get("message");
   return String.valueOf(message.get("content"));
  }
  catch(Exception ex)
  {
   return "The answer service is temporarily unavailable. Retrieved evidence: "+evidence.substring(0,Math.min(1500,evidence.length()));
  }
 }
}
