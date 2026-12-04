package com.example.kda.model;
import jakarta.persistence.*;
@Entity
@Table(name="knowledge_chunks",
        indexes=@Index(name="idx_chunk_tenant",columnList="organization_id"))
public class KnowledgeChunk {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
 private Long id;
 @Column(name="organization_id",nullable=false)
 private Long organizationId;
 @Column(nullable=false)
 private String documentName;
 private int pageNumber;
 @Column(length=6000,nullable=false)
 private String content;
 protected KnowledgeChunk(){}
 public KnowledgeChunk(Long orgId,String doc,int page,String content)
 {
  this.organizationId=orgId;
  this.documentName=doc;
  this.pageNumber=page;
  this.content=content;
 }
 public Long getId()
 {
  return id;
 }
 public Long getOrganizationId()
 {
  return organizationId;
 }
 public String getDocumentName()
 {
  return documentName;
 }
 public int getPageNumber()
 {
  return pageNumber;
 }
 public String getContent()
 {
  return content;
 }
}
