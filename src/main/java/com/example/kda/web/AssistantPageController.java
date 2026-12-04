package com.example.kda.web;
import org.springframework.stereotype.Controller; import org.springframework.web.bind.annotation.*;
@Controller public class AssistantPageController {
 @GetMapping("/assistant/{token}")
 public String assistant()
 {
  return "forward:/assistant.html";
 }
}
