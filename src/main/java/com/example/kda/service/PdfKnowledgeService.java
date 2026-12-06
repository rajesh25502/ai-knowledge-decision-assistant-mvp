
package com.example.kda.service;

import com.example.kda.model.KnowledgeChunk;
import com.example.kda.repo.KnowledgeChunkRepository;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Service
public class PdfKnowledgeService {

 private final KnowledgeChunkRepository chunks;
 private final VectorSearchService vectorSearch;

 public PdfKnowledgeService(KnowledgeChunkRepository chunks, VectorSearchService vectorSearch) {
  this.chunks = chunks;
  this.vectorSearch = vectorSearch;
 }

 @Transactional(rollbackFor = Exception.class)
 public Map<String, Object> upload(Long orgId, MultipartFile file) throws Exception {

  if (file == null || file.isEmpty()) {
   throw new IllegalArgumentException("Please upload a PDF file");
  }

  String name = file.getOriginalFilename();

  if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".pdf"))
  {
   throw new IllegalArgumentException("Please upload a valid PDF file");
  }

  if (file.getSize() > 10L * 1024 * 1024) {
   throw new IllegalArgumentException("PDF exceeds the 10 MB limit");
  }

  List<KnowledgeChunk> extractedChunks = new ArrayList<>();

  int pageCount;

  try (PDDocument pdf = Loader.loadPDF(file.getBytes()))
  {
   pageCount = pdf.getNumberOfPages();
   if (pageCount > 20)
   {
    throw new IllegalArgumentException("PDF exceeds the 20-page limit");
   }

   PDFTextStripper stripper = new PDFTextStripper();

   for (int page = 1; page <= pageCount; page++)
   {
    stripper.setStartPage(page);
    stripper.setEndPage(page);
    String text = stripper.getText(pdf).trim();
    if (!text.isBlank())
    {
     for (String part : split(text, 1000, 150))
     {
      extractedChunks.add(new KnowledgeChunk(orgId, name, page, part));
     }
    }
   }
  }

  if (extractedChunks.isEmpty()) {
   throw new IllegalArgumentException("No readable text found in PDF. Please upload a text-based PDF.");
  }

  // Find and remove the previous document version.
  List<KnowledgeChunk> oldChunks = chunks.findByOrganizationIdAndDocumentName(orgId, name);

  List<String> oldVectorIds = oldChunks.stream().map(KnowledgeChunk::getVectorId)
          .filter(Objects::nonNull).toList();

  vectorSearch.deleteVectors(oldVectorIds);

  chunks.deleteByOrganizationIdAndDocumentName(orgId, name);

  // Save text chunks first to generate their database IDs.
  List<KnowledgeChunk> savedChunks = chunks.saveAll(extractedChunks);

  // Generate and store embeddings using the saved chunk IDs.
  vectorSearch.indexChunks(savedChunks);

  // Persist vector IDs against the relational chunks.
  chunks.saveAll(savedChunks);

  return Map.of("document", name, "pages", pageCount,
          "chunks", savedChunks.size(), "status", "indexed",
          "embeddingModel", "text-embedding-3-small"
  );
 }

 private List<String> split(String text, int chunkSize, int overlap) {
  List<String> result = new ArrayList<>();
  int start = 0;
  while (start < text.length()) {
   int end = Math.min(start + chunkSize, text.length());
   String part = text.substring(start, end).trim();

   if (!part.isBlank()) {
    result.add(part);
   }

   if (end == text.length()) {
    break;
   }

   start = end - overlap;
  }

  return result;
 }

 public List<KnowledgeChunk> list(Long orgId) {
  return chunks.findByOrganizationId(orgId);
 }

 @Transactional(rollbackFor = Exception.class)
 public void delete(Long orgId, String name) {

  List<KnowledgeChunk> existing = chunks.findByOrganizationIdAndDocumentName(orgId, name);

  List<String> vectorIds = existing.stream()
          .map(KnowledgeChunk::getVectorId).filter(Objects::nonNull).toList();

  vectorSearch.deleteVectors(vectorIds);

  chunks.deleteByOrganizationIdAndDocumentName(orgId, name);
 }
}
