package tn.uib.bnpl.gestion_demande.services;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tn.uib.bnpl.gestion_demande.classes.*;
import tn.uib.bnpl.gestion_demande.dto.CreationDemandeCompleteRequest;
import tn.uib.bnpl.gestion_demande.repository.*;
import tn.uib.bnpl.gestion_demande.security.SecurityUtils;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class DemandeServiceImpl implements DemandeService {

    private final DossierClientRepository dossierRepo;
    private final DemandeFinancementRepository demandeRepo;
    private final DocumentDossierRepository documentRepo;
    private final ClientRemoteService clientRemoteService;
    private final ActionClientService actionClientService;
    private final MinioClient minioClient;

    @Value("${minio.bucket:bnpl-documents}")
    private String bucket;

    // URL front pour lien email consentement
    private final String frontBaseUrl = "http://localhost:4200";

    public DemandeServiceImpl(DossierClientRepository dossierRepo,
                              DemandeFinancementRepository demandeRepo,
                              DocumentDossierRepository documentRepo,
                              ClientRemoteService clientRemoteService,
                              MinioClient minioClient,
                              ActionClientService actionClientService) {
        this.dossierRepo = dossierRepo;
        this.demandeRepo = demandeRepo;
        this.documentRepo = documentRepo;
        this.clientRemoteService = clientRemoteService;
        this.minioClient = minioClient;
        this.actionClientService = actionClientService;
    }

    @Override
    public DemandeFinancement creerDemandeComplete(CreationDemandeCompleteRequest request) {
        Long commercantUserId = SecurityUtils.getCurrentUserId();

        Long clientId = clientRemoteService.creerClient(
                request.getNom(),
                request.getPrenom(),
                request.getEmail(),
                request.getTelephone(),
                request.getCin(),
                request.getAdresse(),
                request.getSexe(),
                request.getProfession(),
                request.getEmployeur()
        );

        LocalDateTime now = LocalDateTime.now();

        BigDecimal loyer = safe(request.getLoyerMensuel());
        BigDecimal mensualites = safe(request.getMensualitesCredits());
        BigDecimal autresCharges = safe(request.getAutresChargesFixes());
        BigDecimal chargesMensuelles = loyer.add(mensualites).add(autresCharges);

        BigDecimal revenus = safe(request.getRevenuMensuelNet()).add(safe(request.getAutresRevenusMensuels()));
        BigDecimal tauxEndettement = (revenus.compareTo(BigDecimal.ZERO) > 0)
                ? chargesMensuelles.divide(revenus, 4, RoundingMode.HALF_UP)
                : null;

        DossierClient dossier = new DossierClient(
                clientId,
                genererRef("DOS"),
                now,
                now,
                request.getAncienneteEmploiMois(),
                request.getRevenuMensuelNet(),
                request.getAutresRevenusMensuels(),
                request.getEncoursCredits(),
                request.getLoyerMensuel(),
                request.getMensualitesCredits(),
                request.getAutresChargesFixes(),
                chargesMensuelles,
                tauxEndettement
        );
        dossier = dossierRepo.save(dossier);

        DemandeFinancement demande = new DemandeFinancement(
                dossier,
                commercantUserId,
                genererRef("DEM"),
                request.getMontant(),
                request.getDureeMois(),
                "EN_ATTENTE_CONSENTEMENT",
                now,
                now,
                request.getTypeProduit()
        );
        demande = demandeRepo.save(demande);

        // Upload MinIO + metadata docs
        if (request.getDocuments() != null) {
            for (var docReq : request.getDocuments()) {
                MultipartFile file = docReq.getFile();
                if (file == null || file.isEmpty()) {
                    throw new IllegalArgumentException("Fichier manquant pour le document: " + docReq.getTypeDocument());
                }

                String filename = file.getOriginalFilename();
                if (filename == null || filename.isBlank()) filename = "document";

                String objectKey = "clients/" + clientId
                        + "/dossiers/" + dossier.getId()
                        + "/" + System.currentTimeMillis() + "-" + filename;

                String contentType = file.getContentType();
                if (contentType == null || contentType.isBlank()) {
                    contentType = "application/octet-stream";
                }

                try (InputStream is = file.getInputStream()) {
                    minioClient.putObject(
                            PutObjectArgs.builder()
                                    .bucket(bucket)
                                    .object(objectKey)
                                    .stream(is, file.getSize(), -1)
                                    .contentType(contentType)
                                    .build()
                    );
                } catch (Exception e) {
                    throw new RuntimeException("Upload MinIO échoué pour " + filename, e);
                }

                DocumentDossier doc = new DocumentDossier(
                        dossier,
                        docReq.getTypeDocument(),
                        objectKey,
                        filename,
                        contentType,
                        file.getSize()
                );
                documentRepo.save(doc);
            }
        }

        // IMPORTANT: créer + envoyer lien consentement (2h)
        actionClientService.createActionLink(
                demande.getId(),
                request.getEmail(),
                TypeActionClient.CONSENTEMENT,
                frontBaseUrl
        );

        return demande;
    }

    @Override
    public DemandeFinancement validerConsentementEtSoumettre(String token) {
        Long demandeId = actionClientService.validateTokenForConsent(token);

        DemandeFinancement demande = demandeRepo.findById(demandeId)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable: " + demandeId));

        demande.setStatut("SOUMISE");
        demande.setDateDerniereMiseAJour(LocalDateTime.now());
        return demandeRepo.save(demande);
    }

    @Override
    public List<DemandeFinancement> listerDemandesParClient(Long clientId) {
        Long authId = SecurityUtils.getCurrentUserId();
        if (!authId.equals(clientId)) {
            throw new IllegalStateException("L'id ne correspond pas à l'utilisateur authentifié");
        }
        return demandeRepo.findByCommercantUserId(clientId);
    }

    @Override
    public List<DemandeFinancement> listerDemandesDisponiblesPourBanque() {
        return demandeRepo.findByStatut("SOUMISE");
    }

    private static BigDecimal safe(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static String genererRef(String prefix) {
        return prefix + "-" + System.currentTimeMillis();
    }
}