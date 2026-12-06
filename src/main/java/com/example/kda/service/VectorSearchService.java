
package com.example.kda.service;

import com.example.kda.model.KnowledgeChunk;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VectorSearchService {
    private final VectorStore vectorStore;
    public VectorSearchService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }
    public void indexChunks(List<KnowledgeChunk> chunks) {

        List<Document> documents = new ArrayList<>();
        for (KnowledgeChunk chunk : chunks)
        {

            String vectorId = chunk.getId().toString();
            chunk.setVectorId(vectorId);

            Map<String, Object> metadata = new HashMap<>();

            metadata.put("organizationId", chunk.getOrganizationId());

            metadata.put("documentName", chunk.getDocumentName());

            metadata.put("pageNumber", chunk.getPageNumber());

            documents.add(new Document(vectorId, chunk.getContent(), metadata));
        }

        if (!documents.isEmpty()) {
            vectorStore.add(documents);
        }
    }

    public List<Document> search(Long organizationId, String question) {

        Filter.Expression filter = new Filter.Expression(
                        Filter.ExpressionType.EQ, new Filter.Key("organizationId"),
                        new Filter.Value(organizationId));

        SearchRequest request = SearchRequest.builder().query(question).topK(6)
                        .similarityThreshold(0.60).filterExpression(filter).build();

        return vectorStore.similaritySearch(request);
    }

    public void deleteVectors(List<String> vectorIds) {

        if (vectorIds != null && !vectorIds.isEmpty()) {
            vectorStore.delete(vectorIds);
        }
    }
}
