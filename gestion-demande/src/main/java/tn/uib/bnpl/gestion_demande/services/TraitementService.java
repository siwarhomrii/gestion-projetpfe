package tn.uib.bnpl.gestion_demande.services;

import tn.uib.bnpl.gestion_demande.classes.DemandeFinancement;
import tn.uib.bnpl.gestion_demande.classes.TraitementDemande;

public interface TraitementService {

    // US12 : banque clique "Se saisir" => verrouillage + création traitement EN_COURS
    TraitementDemande seSaisirEtDemarrerAnalyse(Long demandeId);
    DemandeFinancement accepterDemande(Long demandeId, String commentaire);
    // US15 : refuser une demande
    DemandeFinancement refuserDemande(Long demandeId, String motifRefus, String commentaire);
}
