package tn.uib.bnpl.gestion_demande.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.uib.bnpl.gestion_demande.classes.ActionClientToken;
import tn.uib.bnpl.gestion_demande.classes.DemandeFinancement;
import tn.uib.bnpl.gestion_demande.classes.TypeActionClient;
import tn.uib.bnpl.gestion_demande.dto.ClientIdentityDto;
import tn.uib.bnpl.gestion_demande.repository.ActionClientTokenRepository;
import tn.uib.bnpl.gestion_demande.repository.DemandeFinancementRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class ActionClientServiceImpl implements ActionClientService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_ATTEMPTS = 5;

    private final ActionClientTokenRepository tokenRepo;
    private final DemandeFinancementRepository demandeRepo;
    private final ClientRemoteService clientRemoteService;
    private final EmailService emailService;

    public ActionClientServiceImpl(
            ActionClientTokenRepository tokenRepo,
            DemandeFinancementRepository demandeRepo,
            ClientRemoteService clientRemoteService,
            EmailService emailService) {
        this.tokenRepo = tokenRepo;
        this.demandeRepo = demandeRepo;
        this.clientRemoteService = clientRemoteService;
        this.emailService = emailService;
    }

    @Override
    public String createActionLink(Long demandeId, String emailClient, TypeActionClient typeAction, String frontBaseUrl) {
        String token = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();

        ActionClientToken entity = new ActionClientToken(
                token,
                demandeId,
                typeAction,
                emailClient,
                now.plusHours(2),
                now
        );
        tokenRepo.save(entity);

        String base = frontBaseUrl.endsWith("/")
                ? frontBaseUrl.substring(0, frontBaseUrl.length() - 1)
                : frontBaseUrl;
        String url = base + "/action-client?token=" + token;

        emailService.sendSimple(
                emailClient,
                "Lien sécurisé - " + typeAction,
                "Bonjour,\n\nVeuillez utiliser ce lien (valide 2h):\n" + url
        );

        return token;
    }

    @Override
    public void sendOtp(String token, String nom, String prenom, String cin) {
        ActionClientToken entity = tokenRepo.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Token invalide"));

        LocalDateTime now = LocalDateTime.now();

        if (Boolean.TRUE.equals(entity.getUsed())) {
            throw new IllegalStateException("Lien déjà utilisé");
        }
        if (entity.getTokenExpiresAt().isBefore(now)) {
            throw new IllegalStateException("Lien expiré");
        }

        DemandeFinancement demande = demandeRepo.findById(entity.getDemandeId())
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable"));

        Long clientId = demande.getDossierClient().getClientId();

        ClientIdentityDto identity = clientRemoteService.getClientIdentity(clientId);

        boolean match =
                normalize(identity.nom()).equals(normalize(nom)) &&
                normalize(identity.prenom()).equals(normalize(prenom)) &&
                normalize(identity.cin()).equals(normalize(cin));

        if (!match) {
            throw new IllegalArgumentException("Identité client invalide");
        }

        String otp = generateOtp6();

        entity.setOtpHash(sha256(otp));
        entity.setOtpExpiresAt(now.plusMinutes(10));
        entity.setOtpAttempts(0);
        entity.setOtpVerified(false);

        tokenRepo.save(entity);

        emailService.sendSimple(
                entity.getEmailClient(),
                "Code OTP",
                "Votre code OTP est : " + otp + "\nValide 10 minutes."
        );
    }

    @Override
    public void verifyOtp(String token, String otpInput) {
        ActionClientToken entity = tokenRepo.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Token invalide"));

        LocalDateTime now = LocalDateTime.now();

        if (Boolean.TRUE.equals(entity.getUsed())) {
            throw new IllegalStateException("Lien déjà utilisé");
        }
        if (entity.getTokenExpiresAt().isBefore(now)) {
            throw new IllegalStateException("Lien expiré");
        }
        if (entity.getOtpExpiresAt() == null || entity.getOtpExpiresAt().isBefore(now)) {
            throw new IllegalStateException("OTP expiré");
        }

        int attempts = entity.getOtpAttempts() == null ? 0 : entity.getOtpAttempts();
        if (attempts >= MAX_ATTEMPTS) {
            throw new IllegalStateException("Trop de tentatives OTP");
        }

        String inputHash = sha256(otpInput);
        if (!inputHash.equals(entity.getOtpHash())) {
            entity.setOtpAttempts(attempts + 1);
            tokenRepo.save(entity);
            throw new IllegalArgumentException("OTP invalide");
        }

        entity.setOtpVerified(true);
        tokenRepo.save(entity);
    }

    @Override
    public Long validateTokenForConsent(String token) {
        ActionClientToken entity = tokenRepo.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Token invalide"));

        LocalDateTime now = LocalDateTime.now();

        if (Boolean.TRUE.equals(entity.getUsed())) {
            throw new IllegalStateException("Lien déjà utilisé");
        }
        if (entity.getTokenExpiresAt().isBefore(now)) {
            throw new IllegalStateException("Lien expiré");
        }
        if (!Boolean.TRUE.equals(entity.getOtpVerified())) {
            throw new IllegalStateException("OTP non validé");
        }
        if (entity.getTypeAction() != TypeActionClient.CONSENTEMENT) {
            throw new IllegalStateException("Type action invalide pour consentement");
        }

        entity.setUsed(true);
        entity.setUsedAt(now);
        tokenRepo.save(entity);

        return entity.getDemandeId();
    }

    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.trim().toLowerCase(Locale.ROOT);
    }

    private String generateOtp6() {
        int value = RANDOM.nextInt(900_000) + 100_000;
        return String.valueOf(value);
    }

    private String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new RuntimeException("Erreur hash OTP", e);
        }
    }
}