package tn.uib.bnpl.gestion_demande.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.uib.bnpl.gestion_demande.classes.TraitementDemande;
import tn.uib.bnpl.gestion_demande.services.TraitementService;

@RestController
@RequestMapping("/api/demandes")
public class TraitementController {

    private final TraitementService traitementService;

    public TraitementController(TraitementService traitementService) {
        this.traitementService = traitementService;
    }

    
    @PostMapping("/{demandeId}/se-saisir")
    public ResponseEntity<TraitementDemande> seSaisir(
            @PathVariable Long demandeId
    ) {
        TraitementDemande created = traitementService.seSaisirEtDemarrerAnalyse(demandeId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}