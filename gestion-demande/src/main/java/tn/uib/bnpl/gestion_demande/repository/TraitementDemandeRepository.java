package tn.uib.bnpl.gestion_demande.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import tn.uib.bnpl.gestion_demande.classes.TraitementDemande;

import java.util.List;

public interface TraitementDemandeRepository extends JpaRepository<TraitementDemande, Long> {

    List<TraitementDemande> findByDemandeId(Long demandeId);

    List<TraitementDemande> findByUtilisateurBanqueId(Long utilisateurBanqueId);
}