package com.example.kda;
import com.example.kda.service.DecisionEngine; import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class DecisionEngineTest {
 @Test void nonDecisionQuestionDoesNotInvokeRules()
 {
  assertEquals(false,new DecisionEngine()
          .evaluate("What is the policy?","policy says ...")
          .get("required"));
 }
 @Test void eligibilityQuestionUsesStructuredPath()
 {
  assertEquals(true,new DecisionEngine()
          .evaluate("Am I eligible for scholarship?","GPA and semester requirements")
          .get("required"));
 }
}
