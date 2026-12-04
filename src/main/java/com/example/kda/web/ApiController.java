package com.example.kda.web;
import com.example.kda.model.*; import com.example.kda.repo.*; import com.example.kda.service.*; import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*; import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import org.springframework.web.multipart.MultipartFile;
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
 public record Register(
         @NotBlank(message = "Name is required")
         String name,

         @NotBlank(message = "Email is required")
         @Email(message = "Please enter a valid email")
         String email,

         @NotBlank(message = "Password is required")
         @Size(min = 8, message = "Password must be at least 8 characters")
         String password
 ) {}

 public record Login(
         @NotBlank(message = "Email is required")
         @Email(message = "Please enter a valid email")
         String email,

         @NotBlank(message = "Password is required")
         String password
 ) {}
 public record Ask(
         @NotBlank(message = "Assistant token is required")
         String assistantToken,

         @NotBlank(message = "Question cannot be empty")
         @Size(max = 2000, message = "Question cannot exceed 2000 characters")
         String question
 ) {}
 @PostMapping("/auth/register")
 public ResponseEntity<Map<String, Object>> register(
         @Valid @RequestBody Register request) {

  Map<String, Object> response = auth.register(
          request.name(),
          request.email(),
          request.password()
  );

  return ResponseEntity.status(HttpStatus.CREATED).body(response);
 }

 @PostMapping("/auth/login")
 public ResponseEntity<Map<String, Object>> login(
         @Valid @RequestBody Login request) {

  Map<String, Object> response = auth.login(
          request.email(),
          request.password()
  );

  return ResponseEntity.ok(response);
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

  Long orgId = tenant(r);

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
 public ResponseEntity<Map<String, Object>> assistant(HttpServletRequest request) {

  Long orgId = tenant(request);

  Organization organization = orgs.findById(orgId)
          .orElseThrow(() -> new ResponseStatusException(
                  HttpStatus.NOT_FOUND, "Organization not found"));

  String token = organization.getAssistantToken();

  String assistantUrl = "http://localhost:8080/assistant/" + token;

  String embedCode = """
            <iframe
                src="%s"
                width="400"
                height="600"
                style="border: none;"
                allow="clipboard-write">
            </iframe>
            """.formatted(assistantUrl);

  return ResponseEntity.ok(Map.of(
          "success", true,
          "message", "Assistant details retrieved successfully.",
          "assistantUrl", assistantUrl,
          "embedCode", embedCode,
          "token", token
  ));
 }
 @PostMapping("/assistant/regenerate")
 public ResponseEntity<Map<String, Object>> regenerate(HttpServletRequest request) {

  Long orgId = tenant(request);

  Organization organization = orgs.findById(orgId)
          .orElseThrow(() -> new ResponseStatusException(
                  HttpStatus.NOT_FOUND, "Organization not found"));

  // Generate a new assistant token
  organization.regenerateToken();

  // Save updated organization
  orgs.save(organization);

  String token = organization.getAssistantToken();
  String assistantUrl = "http://localhost:8080/assistant/" + token;

  String embedCode = """
            <iframe
                src="%s"
                width="400"
                height="600"
                style="border: none;">
            </iframe>
            """.formatted(assistantUrl);

  return ResponseEntity.ok(Map.of(
          "success", true,
          "message", "Assistant token regenerated successfully.",
          "token", token,
          "assistantUrl", assistantUrl,
          "embedCode", embedCode
  ));
 }
 @PostMapping("/ask")
 public ResponseEntity<Map<String, Object>> ask(
         @Valid @RequestBody Ask request) {

  if (request.assistantToken() == null ||
          request.assistantToken().isBlank()) {

   throw new ResponseStatusException(
           HttpStatus.BAD_REQUEST,
           "Assistant token is required");
  }

  if (request.question() == null ||
          request.question().isBlank()) {

   throw new ResponseStatusException(
           HttpStatus.BAD_REQUEST,
           "Question cannot be empty");
  }

  Map<String, Object> answer = answers.ask(
          request.assistantToken(),
          request.question()
  );

  return ResponseEntity.ok(Map.of(
          "success", true,
          "message", "Answer generated successfully.",
          "data", answer
  ));
 }
 @GetMapping("/public/assistant/{token}")
 public ResponseEntity<Map<String, Object>> publicAssistant(
         @PathVariable String token) {

  Organization organization = orgs.findByAssistantToken(token)
          .orElseThrow(() -> new ResponseStatusException(
                  HttpStatus.NOT_FOUND,
                  "Assistant not found or invalid token"
          ));

  return ResponseEntity.ok(Map.of(
          "success", true,
          "message", "Assistant details retrieved successfully",
          "data", Map.of(
                  "organization", organization.getName()
          )
  ));
 }
}
