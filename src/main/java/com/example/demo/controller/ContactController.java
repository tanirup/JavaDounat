package com.example.demo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ContactController {

    @GetMapping("/contact")
    public String contactForm() {
        return "contact";
    }

    @PostMapping("/contact")
    public String contactSubmit(@RequestParam(required = false) String name,
                                @RequestParam(required = false) String email,
                                @RequestParam(required = false) String subject,
                                @RequestParam(required = false) String message,
                                Model model) {
        String error = null;
        if (name == null || name.isBlank()) {
            error = "お名前を入力してください。";
        } else if (email == null || email.isBlank() || !email.contains("@")) {
            error = "メールアドレスを正しく入力してください。";
        } else if (message == null || message.isBlank()) {
            error = "お問い合わせ内容を入力してください。";
        }
        if (error != null) {
            model.addAttribute("errorMessage", error);
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            model.addAttribute("subject", subject);
            model.addAttribute("message", message);
            return "contact";
        }
        return "redirect:/contact/complete";
    }

    @GetMapping("/contact/complete")
    public String contactComplete() {
        return "contact-complete";
    }
}
