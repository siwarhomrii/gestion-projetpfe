package tn.uib.bnpl.gestion_demande.classes;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
    uniqueConstraints = @UniqueConstraint(columnNames = {"demande_id", "banque_user_id"})
)
public class AffectationDemandeBanque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "demande_id", nullable = false)
    private DemandeFinancement demande;

    @Column(name = "banque_user_id", nullable = false)
    private Long banqueUserId; // id du user banque (JWT id)

    // renvoyé par l’IA (ou 0 si tu veux simplifier)
    @Column(nullable = false)
    private Integer scoreInterne;

    // ROUTE, VERROUILLEE, DEVERROUILLEE, EXPIRE (ex: on peut aussi déduire EXPIRE via dateExpiration)
    @Column(nullable = false)
    private String statut;

    private LocalDateTime dateVerrouillage;
    private LocalDateTime dateExpiration;

    protected AffectationDemandeBanque() {}

    public AffectationDemandeBanque(DemandeFinancement demande,
                                     Long banqueUserId,
                                     Integer scoreInterne,
                                     String statut) {
        this.demande = demande;
        this.banqueUserId = banqueUserId;
        this.scoreInterne = scoreInterne;
        this.statut = statut;
    }

    public Long getId() {
        return id;
    }

    public DemandeFinancement getDemande() {
        return demande;
    }

    public void setDemande(DemandeFinancement demande) {
        this.demande = demande;
    }

    public Long getBanqueUserId() {
        return banqueUserId;
    }

    public void setBanqueUserId(Long banqueUserId) {
        this.banqueUserId = banqueUserId;
    }

    public Integer getScoreInterne() {
        return scoreInterne;
    }

    public void setScoreInterne(Integer scoreInterne) {
        this.scoreInterne = scoreInterne;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public LocalDateTime getDateVerrouillage() {
        return dateVerrouillage;
    }

    public void setDateVerrouillage(LocalDateTime dateVerrouillage) {
        this.dateVerrouillage = dateVerrouillage;
    }

    public LocalDateTime getDateExpiration() {
        return dateExpiration;
    }

    public void setDateExpiration(LocalDateTime dateExpiration) {
        this.dateExpiration = dateExpiration;
    }
}