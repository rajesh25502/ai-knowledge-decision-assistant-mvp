package com.example.kda.web;
import com.example.kda.model.*; import com.example.kda.repo.*; import com.example.kda.service.*; import jakarta.servlet.http.HttpServletRequest; import jakarta.validation.constraints.*; import org.springframework.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*; import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class ApiController {
 private final AuthService auth;
 private final PdfKnowledgeService knowledge;
 private final OrganizationRepository orgs;
 private final AnswerService answers;
 public ApiController(AuthService a,PdfKnowledgeService k,OrganizationRepository o,AnswerService s)
 {
  auth=a;
  knowledge=k;
  orgs=o;
  answers=s;
 }
 record Register(@NotBlank String name,@Email String email,@Size(min=8) String password){}
 record Login(String email,String password){}
 record Ask(String assistantToken,String question){}
 @PostMapping("/auth/register")
 public Map<String,Object> register(@RequestBody Register r)
 {
  return auth.register(r.name(),r.email(),r.password());
 }
 @PostMapping("/auth/login") public Map<String,Object> login(@RequestBody Login r)
 {
  return auth.login(r.email(),r.password());
 }
 private Long tenant(HttpServletRequest r)
 {
  Object id=r.getAttribute("orgId");
  if(id==null)
   throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Login required");
  return (Long)id;
 }

 @PostMapping("/documents")
 public ResponseEntity<Map<String, Object>> upload(
         @RequestParam("file") MultipartFile file,
         HttpServletRequest r) throws Exception {

  Long id = tenant(r);

  if (file == null || file.isEmpty()) {
   return ResponseEntity.badRequest().body(Map.of(
           "success", false,
           "message", "Please select a PDF file."
   ));
  }

  String fileName = file.getOriginalFilename();

  long documentCount = knowledge.list(id)
          .stream()
          .map(KnowledgeChunk::getDocumentName)
          .distinct()
          .filter(name -> !name.equals(fileName))
          .count();

  if (documentCount >= 10) {
   return ResponseEntity.badRequest().body(Map.of(
           "success", false,
           "message", "Maximum 10 PDF documents allowed per organization.",
           "maximumDocuments", 10
   ));
  }

  Map<String, Object> result = knowledge.upload(id, file);

  return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
          "success", true,
          "message", "PDF uploaded and indexed successfully.",
          "document", result.get("document"),
          "pages", result.get("pages"),
          "chunks", result.get("chunks"),
          "status", result.get("status")
  ));
 }

 @GetMapping("/documents")
 public Map<String,Object> docs(HttpServletRequest r)
 {
  Long orgId = tenant(r);

  List<KnowledgeChunk> allChunks = knowledge.list(orgId);

  // Check whether documents exist
  if (allChunks.isEmpty()) {
   return Map.of(
           "success", true,
           "message", "No documents are present. Please upload a PDF document.",
           "totalDocuments", 0,
           "documents", List.of()
   );
  }

  // Group chunks by document name
  List<Map<String, Object>> documents = allChunks.stream()
          .collect(Collectors.groupingBy(
                  KnowledgeChunk::getDocumentName
          ))
          .entrySet()
          .stream()
          .map(e -> Map.<String, Object>of(
                  "name", e.getKey(),
                  "chunks", e.getValue().size(),
                  "pages", e.getValue().stream()
                          .map(KnowledgeChunk::getPageNumber)
                          .distinct()
                          .count()
          ))
          .toList();

  return Map.of(
          "success", true,
          "message", "Documents retrieved successfully.",
          "totalDocuments", documents.size(),
          "documents", documents
  );
 }
 @DeleteMapping("/documents")
 public ResponseEntity<Map<String, Object>> delete(
         @RequestParam String name,
         HttpServletRequest r) {

  System.out.println("========== DELETE API CALLED ==========");

  System.out.println("Document name: " + name);

  System.out.println("Authentication: " +
          SecurityContextHolder.getContext()
                  .getAuthentication());

  Long orgId = tenant(r);

  System.out.println("Organization ID: " + orgId);

  List<KnowledgeChunk> existing =
          knowledge.list(orgId).stream()
                  .filter(chunk ->
                          chunk.getDocumentName().equals(name))
                  .toList();

  if (existing.isEmpty()) {
   return ResponseEntity.status(HttpStatus.NOT_FOUND)
           .body(Map.of(
                   "success", false,
                   "message", "Document not found: " + name
           ));
  }

  knowledge.delete(orgId, name);

  return ResponseEntity.ok(Map.of(
          "success", true,
          "message", "Document deleted successfully.",
          "document", name
  ));
 }
 @GetMapping("/assistant")
 public Map<String,Object> assistant(HttpServletRequest r)
 {
  Organization o=orgs.findById(tenant(r)).orElseThrow();
  return Map.of("url","http://localhost:8080/assistant/"+o.getAssistantToken(),"embedCode","<iframe src=\"http://localhost:8080/assistant/"+o.getAssistantToken()+"\" width=\"400\" height=\"600\"></iframe>","token",o.getAssistantToken());
 }
 @PostMapping("/assistant/regenerate")
 public Map<String,Object> regenerate(HttpServletRequest r)
 {
  Organization o=orgs.findById(tenant(r)).orElseThrow();
  o.regenerateToken();
  orgs.save(o);
  return Map.of("token",o.getAssistantToken());
 }
 @PostMapping("/ask")
 public Map<String,Object> ask(@RequestBody Ask a)
 {
  return answers.ask(a.assistantToken(),a.question());
 }
 @GetMapping("/public/assistant/{token}")
 public Map<String,Object> publicAssistant(@PathVariable String token)
 {
  Organization o=orgs.findByAssistantToken(token).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
  return Map.of("organization",o.getName());
 }
}
