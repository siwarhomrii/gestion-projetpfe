package tn.uib.bnpl.gestion_demande.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.uib.bnpl.gestion_demande.classes.AffectationDemandeBanque;
import tn.uib.bnpl.gestion_demande.classes.DemandeFinancement;
import tn.uib.bnpl.gestion_demande.classes.TraitementDemande;
import tn.uib.bnpl.gestion_demande.repository.AffectationDemandeBanqueRepository;
import tn.uib.bnpl.gestion_demande.repository.DemandeFinancementRepository;
import tn.uib.bnpl.gestion_demande.repository.TraitementDemandeRepository;
import tn.uib.bnpl.gestion_demande.security.SecurityUtils;

import java.time.LocalDateTime;

@Service
@Transactional
public class TraitementServiceImpl implements TraitementService {

    private final AffectationDemandeBanqueRepository affectationRepo;
    private final DemandeFinancementRepository demandeRepo;
    private final TraitementDemandeRepository traitementRepo;

    public TraitementServiceImpl(
            AffectationDemandeBanqueRepository affectationRepo,
            DemandeFinancementRepository demandeRepo,
            TraitementDemandeRepository traitementRepo
    ) {
        this.affectationRepo = affectationRepo;
        this.demandeRepo = demandeRepo;
        this.traitementRepo = traitementRepo;
    }

    @Override
    public TraitementDemande seSaisirEtDemarrerAnalyse(Long demandeId) {
        Long banqueUserId = SecurityUtils.getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        // Vérifier que la demande est bien visible (candidature ROUTE) pour cette banque
        // et qu'elle n'est pas verrouillée non expirée (exclu déjà par la requête du repo).
        boolean isCandidate = affectationRepo.findDemandesBanqueNonVerrouillees(banqueUserId, now)
                .stream()
                .anyMatch(d -> d.getId().equals(demandeId));

        if (!isCandidate) {
            throw new IllegalStateException("Demande non candidate pour cette banque ou déjà verrouillée");
        }

        // Récupérer la ligne ROUTE de cette banque (pour passer en VERROUILLEE)
        AffectationDemandeBanque affectation = affectationRepo
                .findByDemandeIdAndBanqueUserIdAndStatut(demandeId, banqueUserId,"ROUTE")
                .orElseThrow(() -> new IllegalStateException("Affectation ROUTE introuvable pour cette banque"));

        if (!"ROUTE".equals(affectation.getStatut())) {
            throw new IllegalStateException("Statut invalide pour se saisir: " + affectation.getStatut());
        }

        LocalDateTime expiration = now.plusHours(48);

        affectation.setStatut("VERROUILLEE");
        affectation.setDateVerrouillage(now);
        affectation.setDateExpiration(expiration);
        affectationRepo.save(affectation);

        DemandeFinancement demande = demandeRepo.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable: " + demandeId));

        TraitementDemande traitement = new TraitementDemande();
        traitement.setDemande(demande);
        traitement.setUtilisateurBanqueId(banqueUserId);
        traitement.setDecision("EN_COURS");
        traitement.setDateDebutTraitement(now);

        TraitementDemande saved = traitementRepo.save(traitement);

        demande.setStatut("EN_COURS_ANALYSE");
        demande.setDateDerniereMiseAJour(now);
        demandeRepo.save(demande);

        return saved;
    }

    @Override
    public DemandeFinancement accepterDemande(Long demandeId, String commentaire) {
        Long banqueUserId = SecurityUtils.getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        AffectationDemandeBanque lock = affectationRepo
                .findActiveVerrouillage(demandeId, banqueUserId, now)
                .orElseThrow(() -> new IllegalStateException("Demande non verrouillée pour cette banque (ou verrou expiré)"));

        DemandeFinancement demande = demandeRepo.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable: " + demandeId));

        TraitementDemande traitement = new TraitementDemande();
        traitement.setDemande(demande);
        traitement.setUtilisateurBanqueId(banqueUserId);
        traitement.setDecision("ACCEPTEE");
        traitement.setDateDebutTraitement(now);
        // Si TraitementDemande a un setCommentaire, alors tu peux ajouter:
        // traitement.setCommentaire(commentaire);

        traitementRepo.save(traitement);

        // Mise à jour statut global => plus visible par les autres banques (si tes queries filtrent)
        demande.setStatut("ACCEPTEE");
        demande.setDateDerniereMiseAJour(now);
        demandeRepo.save(demande);

        // Déverrouillage
        lock.setStatut("DEVERROUILLEE");
        lock.setDateVerrouillage(null);
        lock.setDateExpiration(null);
        affectationRepo.save(lock);

        return demande;
    }

    @Override
    public DemandeFinancement refuserDemande(Long demandeId, String motifRefus, String commentaire) {
        Long banqueUserId = SecurityUtils.getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        AffectationDemandeBanque lock = affectationRepo
                .findActiveVerrouillage(demandeId, banqueUserId, now)
                .orElseThrow(() -> new IllegalStateException("Demande non verrouillée pour cette banque (ou verrou expiré)"));

        DemandeFinancement demande = demandeRepo.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable: " + demandeId));

        TraitementDemande traitement = new TraitementDemande();
        traitement.setDemande(demande);
        traitement.setUtilisateurBanqueId(banqueUserId);
        traitement.setDecision("REFUSEE");
        traitement.setDateDebutTraitement(now);
        // Si TraitementDemande a setMotifRefus/setCommentaire, alors :
        // traitement.setMotifRefus(motifRefus);
        // traitement.setCommentaire(commentaire);

        traitementRepo.save(traitement);

        long remainingRouteBanksNotRefused = affectationRepo.countRouteBanksNotRefused(demandeId);
        if (remainingRouteBanksNotRefused == 0) {
            demande.setStatut("REFUSEE");
        } else {
            // il reste des banques candidates possibles
            demande.setStatut("SOUMISE");
        }
        demande.setDateDerniereMiseAJour(now);
        demandeRepo.save(demande);

        // Déverrouillage
        lock.setStatut("DEVERROUILLEE");
        lock.setDateVerrouillage(null);
        lock.setDateExpiration(null);
        affectationRepo.save(lock);

        return demande;
    }
}