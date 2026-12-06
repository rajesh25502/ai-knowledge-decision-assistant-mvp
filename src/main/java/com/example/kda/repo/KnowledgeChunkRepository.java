package com.example.kda.repo;
import com.example.kda.model.KnowledgeChunk; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk,Long>
{
 List<KnowledgeChunk> findByOrganizationId(Long organizationId);
 List<KnowledgeChunk> findByOrganizationIdAndDocumentName(
         Long organizationId,
         String documentName
 );

 void deleteByOrganizationIdAndDocumentName(Long organizationId,String documentName);
 long countDistinctByOrganizationId(Long organizationId);
}
