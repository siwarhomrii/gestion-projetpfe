package tn.uib.bnpl.gestion_demande.services;

import tn.uib.bnpl.gestion_demande.classes.DemandeFinancement;
import tn.uib.bnpl.gestion_demande.dto.CreationDemandeCompleteRequest;

import java.util.List;

public interface DemandeService {

    // US05/US06/US07 + création client, dossier, demande et création des docs (metadata + objectKey)
    DemandeFinancement creerDemandeComplete(CreationDemandeCompleteRequest request);

    // US10 : consentement client => soumettre
    DemandeFinancement validerConsentementEtSoumettre(String token);

    // US09 : commerçant consulte ses demandes
    List<DemandeFinancement> listerDemandesParClient(Long clientId);

    // US11 : banque consulte les demandes disponibles (simplifié Sprint 1)
    List<DemandeFinancement> listerDemandesDisponiblesPourBanque();
}