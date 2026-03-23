package tn.uib.bnpl.gestion_demande.services;

import tn.uib.bnpl.gestion_demande.dto.ClientIdentityDto;

public interface ClientRemoteService {

    Long creerClient(String nom, String prenom, String email, String telephone, String cin,
                     String adresse, String sexe, String profession, String employeur);

    ClientIdentityDto getClientIdentity(Long clientId);
}