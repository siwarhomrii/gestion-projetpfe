package tn.uib.bnpl.gestion_demande.classes;


import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class TraitementDemande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Demande concernée
    @ManyToOne(optional = false)
    private DemandeFinancement demande;

    // Id de l'utilisateur (profil banque) dans le microservice gestion-utilisateur
    @Column(nullable = false)
    private Long utilisateurBanqueId;

    // EN_COURS, ACCEPTEE, REFUSEE
    @Column(nullable = false)
    private String decision;

    private String motifRefus;
    private String commentaire;

    private LocalDateTime dateDebutTraitement;
    private LocalDateTime dateDecision;

    // Getters / setters

    public Long getId() {
        return id;
    }

    public DemandeFinancement getDemande() {
        return demande;
    }

    public void setDemande(DemandeFinancement demande) {
        this.demande = demande;
    }

    public Long getUtilisateurBanqueId() {
        return utilisateurBanqueId;
    }

    public void setUtilisateurBanqueId(Long utilisateurBanqueId) {
        this.utilisateurBanqueId = utilisateurBanqueId;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getMotifRefus() {
        return motifRefus;
    }

    public void setMotifRefus(String motifRefus) {
        this.motifRefus = motifRefus;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }

    public LocalDateTime getDateDebutTraitement() {
        return dateDebutTraitement;
    }

    public void setDateDebutTraitement(LocalDateTime dateDebutTraitement) {
        this.dateDebutTraitement = dateDebutTraitement;
    }

    public LocalDateTime getDateDecision() {
        return dateDecision;
    }

    public void setDateDecision(LocalDateTime dateDecision) {
        this.dateDecision = dateDecision;
    }
}