
package com.ultrakey.invoice.controller;

import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SettingsController {

    private static final Set<String> ALLOWED_SECTIONS = Set.of(
        "general",
        "business",
        "quotes",
        "invoices",
        "payments",
        "tax",
        "emails",
        "pdf",
        "translate",
        "extras",
        "licenses"
    );

    // Display Settings page
    @GetMapping("/settings")
    public String showSettings() {
        return "settings";
    }

    // Handle Settings form submission
    @PostMapping("/settings/save")
    public String saveSettings(
            @RequestParam("section") String section,
            RedirectAttributes redirectAttributes) {

        if (section == null || !ALLOWED_SECTIONS.contains(
                section.trim().toLowerCase())) {

            redirectAttributes.addFlashAttribute(
                "errorMessage",
                "Invalid settings section!"
            );

            return "redirect:/settings";
        }

        String sectionName = section.trim().toLowerCase();

        String displayName = sectionName.substring(0, 1).toUpperCase()
                + sectionName.substring(1);

        // Settings database persistence can be added here.

        redirectAttributes.addFlashAttribute(
            "successMessage",
            displayName + " settings submitted successfully!"
        );

        return "redirect:/settings";
    }
}
