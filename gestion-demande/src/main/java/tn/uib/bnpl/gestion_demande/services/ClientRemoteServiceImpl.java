package tn.uib.bnpl.gestion_demande.services;


import org.springframework.stereotype.Service;
import tn.uib.bnpl.gestion_demande.config.ClientUtilisateurFeign;
import tn.uib.bnpl.gestion_demande.dto.ClientIdentityDto;
import tn.uib.bnpl.gestion_demande.services.ClientRemoteService;

@Service
public class ClientRemoteServiceImpl implements ClientRemoteService {

    private final ClientUtilisateurFeign clientUtilisateurFeign;

    public ClientRemoteServiceImpl(ClientUtilisateurFeign clientUtilisateurFeign) {
        this.clientUtilisateurFeign = clientUtilisateurFeign;
    }

    @Override
    public Long creerClient(String nom, String prenom, String email, String telephone, String cin,
                            String adresse, String sexe, String profession, String employeur) {
        ClientUtilisateurFeign.ClientCreationRequest req = new ClientUtilisateurFeign.ClientCreationRequest();
        req.setNom(nom);
        req.setPrenom(prenom);
        req.setEmail(email);
        req.setTelephone(telephone);
        req.setCin(cin);
        req.setAdresse(adresse);
        req.setSexe(sexe);
        req.setProfession(profession);
        req.setEmployeur(employeur);

        ClientUtilisateurFeign.ClientResponse resp = clientUtilisateurFeign.creerClient(req);
        return resp.getId();
    }
    @Override
    public ClientIdentityDto getClientIdentity(Long clientId) {
        ClientUtilisateurFeign.ClientIdentityResponse r = clientUtilisateurFeign.getClientIdentity(clientId);
        return new ClientIdentityDto(r.getId(), r.getNom(), r.getPrenom(), r.getCin(), r.getEmail());
    }
}
