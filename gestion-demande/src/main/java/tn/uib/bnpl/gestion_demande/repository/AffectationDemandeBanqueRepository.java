package tn.uib.bnpl.gestion_demande.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.uib.bnpl.gestion_demande.classes.AffectationDemandeBanque;
import tn.uib.bnpl.gestion_demande.classes.DemandeFinancement;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AffectationDemandeBanqueRepository extends JpaRepository<AffectationDemandeBanque, Long> {

    Optional<AffectationDemandeBanque> findByDemandeIdAndBanqueUserIdAndStatut(
            Long demandeId,
            Long banqueUserId,
            String statut
    );

    Optional<AffectationDemandeBanque> findByDemandeIdAndStatutAndDateExpirationAfter(
            Long demandeId,
            String statut,
            LocalDateTime now
    );
    

    // Liste ROUTE d’une banque MAIS sans celles verrouillées non expirées
    // + ne montre que les demandes globalement SOUMISE (pour que ACCEPTEE ne s'affiche plus)
    @Query("""
        select a.demande
        from AffectationDemandeBanque a
        where a.banqueUserId = :banqueUserId
          and a.statut = 'ROUTE'
          and a.demande.statut = 'SOUMISE'
          and not exists (
              select 1
              from AffectationDemandeBanque v
              where v.demande.id = a.demande.id
                and v.statut = 'VERROUILLEE'
                and v.dateExpiration > :now
          )
    """)
    List<DemandeFinancement> findDemandesBanqueNonVerrouillees(
            @Param("banqueUserId") Long banqueUserId,
            @Param("now") LocalDateTime now
    );

    @Query("""
        select a
        from AffectationDemandeBanque a
        where a.demande.id = :demandeId
          and a.banqueUserId = :banqueUserId
          and a.statut = 'VERROUILLEE'
          and a.dateExpiration > :now
    """)
    Optional<AffectationDemandeBanque> findActiveVerrouillage(
            @Param("demandeId") Long demandeId,
            @Param("banqueUserId") Long banqueUserId,
            @Param("now") LocalDateTime now
    );

    @Query("""
        select count(a)
        from AffectationDemandeBanque a
        where a.demande.id = :demandeId
          and a.statut = 'ROUTE'
          and not exists (
              select 1
              from TraitementDemande t
              where t.demande.id = :demandeId
                and t.utilisateurBanqueId = a.banqueUserId
                and t.decision = 'REFUSEE'
          )
    """)
    long countRouteBanksNotRefused(@Param("demandeId") Long demandeId);
}