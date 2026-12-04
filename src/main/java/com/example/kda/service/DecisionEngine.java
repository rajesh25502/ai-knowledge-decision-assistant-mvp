package com.example.kda.service;
import org.springframework.stereotype.Component; import java.util.*; import java.util.concurrent.*;
@Component public class DecisionEngine {
 public Map<String,Object> evaluate(String question,String evidence)
 {
  String q=question.toLowerCase(), e=evidence.toLowerCase();
  CompletableFuture<Boolean> gpa=
          CompletableFuture.supplyAsync(()->q.contains("gpa")&&(e.contains("gpa")||e.contains("grade point")));
  CompletableFuture<Boolean> year=
          CompletableFuture.supplyAsync(()->q.contains("year")&&(e.contains("year")||e.contains("semester")));
  CompletableFuture<Boolean> conflict=
          CompletableFuture.supplyAsync(()->q.contains("sports")&&(e.contains("sports")||e.contains("athletic")));
  boolean hasStructured=
          q.contains("eligible")||q.contains("qualify")||q.contains("scholarship")||q.contains("approval");
  if(!hasStructured)
   return Map.of("required",false,"type","NONE");
  return Map.of("required",true,
          "type","BOOLEAN_AND_EVIDENCE_CHECK",
          "checks",Map.of("gpaEvidencePresent",gpa.join(),
                  "yearEvidencePresent",year.join(),
                  "sportsPolicyPresent",conflict.join()),
          "note","These are evidence-presence checks, not an eligibility verdict. " +
                  "Exact policy thresholds must be extracted from source evidence.");
 }
}
