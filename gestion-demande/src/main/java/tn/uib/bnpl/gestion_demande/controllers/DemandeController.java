package tn.uib.bnpl.gestion_demande.controllers;

import tn.uib.bnpl.gestion_demande.classes.DemandeFinancement;
import tn.uib.bnpl.gestion_demande.dto.CreationDemandeCompleteRequest;
import tn.uib.bnpl.gestion_demande.services.DemandeService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/demandes")
public class DemandeController {

    private final DemandeService demandeService;

    public DemandeController(DemandeService demandeService) {
        this.demandeService = demandeService;
    }

    // US05/US06/US07 : créer client + dossier + demande + docs (MinIO)
    @PostMapping("/creation-complete")
    public DemandeFinancement creerDemandeComplete(@ModelAttribute CreationDemandeCompleteRequest request) {
        return demandeService.creerDemandeComplete(request);
    }

    // US10 : confirmation consentement via token (lien email + OTP déjà validé)
    @PostMapping("/consentement/confirm")
    public ResponseEntity<DemandeFinancement> validerConsentement(
            @RequestParam String token
    ) {
        DemandeFinancement updated = demandeService.validerConsentementEtSoumettre(token);
        return ResponseEntity.ok(updated);
    }

    // US09 : commerçant consulte ses demandes
    @GetMapping("/par-client")
    public ResponseEntity<List<DemandeFinancement>> listerDemandesParClient(
            @RequestParam Long clientId
    ) {
        return ResponseEntity.ok(demandeService.listerDemandesParClient(clientId));
    }

    // US11 : banque voit les demandes disponibles (Sprint 1 simplifié)
    @GetMapping("/banque/disponibles")
    public ResponseEntity<List<DemandeFinancement>> listerDemandesDisponiblesPourBanque() {
        return ResponseEntity.ok(demandeService.listerDemandesDisponiblesPourBanque());
    }
}