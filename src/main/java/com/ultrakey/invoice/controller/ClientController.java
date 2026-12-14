
package com.ultrakey.invoice.controller;

import com.ultrakey.invoice.entity.Client;
import com.ultrakey.invoice.repository.ClientRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ClientController {

    private final ClientRepository clientRepository;

    public ClientController(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    // Display all clients
    @GetMapping("/clients")
    public String showClients(Model model) {
        model.addAttribute("clients", clientRepository.findAll());
        return "clients";
    }

    // Open Add Client page
    @GetMapping("/clients/new")
    public String addClientForm(Model model) {
        model.addAttribute("client", new Client());
        return "add-client";
    }

    // Save new client
    @PostMapping("/clients/save")
    public String saveClient(
            Client client,
            RedirectAttributes redirectAttributes) {

        clientRepository.save(client);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Client saved successfully!"
        );

        return "redirect:/clients";
    }

    // Open Edit Client page
    @GetMapping("/clients/edit/{id}")
    public String editClientForm(
            @PathVariable Long id,
            Model model) {

        Client client = clientRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Client not found"));

        model.addAttribute("client", client);

        return "edit-client";
    }

    // Update existing client
    @PostMapping("/clients/update/{id}")
    public String updateClient(
            @PathVariable Long id,
            Client updatedClient,
            RedirectAttributes redirectAttributes) {

        Client existingClient = clientRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Client not found"));

        existingClient.setName(updatedClient.getName());
        existingClient.setCompany(updatedClient.getCompany());
        existingClient.setEmail(updatedClient.getEmail());
        existingClient.setPhone(updatedClient.getPhone());
        existingClient.setAddress(updatedClient.getAddress());

        clientRepository.save(existingClient);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Client updated successfully!"
        );

        return "redirect:/clients";
    }

    // Delete client
    @PostMapping("/clients/delete/{id}")
    public String deleteClient(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        Client client = clientRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Client not found"));

        clientRepository.delete(client);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Client deleted successfully!"
        );

        return "redirect:/clients";
    }
}
