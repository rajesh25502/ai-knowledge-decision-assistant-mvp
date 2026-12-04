package com.example.kda.service;
import org.springframework.transaction.annotation.Transactional;
import com.example.kda.model.KnowledgeChunk; import com.example.kda.repo.KnowledgeChunkRepository; import org.apache.pdfbox.Loader; import org.apache.pdfbox.pdmodel.PDDocument; import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service; import org.springframework.web.multipart.MultipartFile; import java.util.*;
@Service public class PdfKnowledgeService {
 private final KnowledgeChunkRepository chunks;
 public PdfKnowledgeService(KnowledgeChunkRepository c)
 {
  chunks=c;
 }

 @Transactional(rollbackFor = Exception.class)
 public Map<String, Object> upload(Long orgId, MultipartFile file)
         throws Exception {

  if (file == null || file.isEmpty()) {
   throw new IllegalArgumentException("Please upload a PDF file");
  }

  String name = file.getOriginalFilename();

  if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
   throw new IllegalArgumentException("Please upload a valid PDF file");
  }

  if (file.getSize() > 10L * 1024 * 1024) {
   throw new IllegalArgumentException("PDF exceeds the 10 MB limit");
  }

  List<KnowledgeChunk> extractedChunks = new ArrayList<>();

  try (PDDocument pdf = Loader.loadPDF(file.getBytes())) {

   if (pdf.getNumberOfPages() > 20) {
    throw new IllegalArgumentException(
            "PDF exceeds the 20-page limit"
    );
   }

   PDFTextStripper stripper = new PDFTextStripper();

   for (int p = 1; p <= pdf.getNumberOfPages(); p++) {

    stripper.setStartPage(p);
    stripper.setEndPage(p);

    String text = stripper.getText(pdf).trim();

    if (!text.isBlank()) {
     for (String part : split(text, 1000)) {
      extractedChunks.add(
              new KnowledgeChunk(orgId, name, p, part)
      );
     }
    }
   }

   // Do not replace an existing document with an empty extraction
   if (extractedChunks.isEmpty()) {
    throw new IllegalArgumentException(
            "No readable text found in PDF. " +
                    "Please upload a text-based PDF."
    );
   }

   // Replace existing document only after successful extraction
   chunks.deleteByOrganizationIdAndDocumentName(orgId, name);

   chunks.saveAll(extractedChunks);

   return Map.of(
           "document", name,
           "pages", pdf.getNumberOfPages(),
           "chunks", extractedChunks.size(),
           "status", "indexed"
   );
  }
 }

 private List<String> split(String s,int n)
 {
  List<String> out=new ArrayList<>();
  for(int i=0;i<s.length();i+=n)
   out.add(s.substring(i,Math.min(s.length(),i+n)));
  return out;
 }
 public List<KnowledgeChunk> list(Long id)
 {
  return chunks.findByOrganizationId(id);
 }
 @Transactional
 public void delete(Long orgId, String name) {
  chunks.deleteByOrganizationIdAndDocumentName(orgId, name);
 }
}
