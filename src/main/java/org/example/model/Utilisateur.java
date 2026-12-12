package org.example.model;

public class Utilisateur {
    private String login;
    private String motDePasse;
    private String nom;
    private String photo; // chemin relatif vers l'image de profil (peut être null)

    public Utilisateur() {
    }

    public Utilisateur(String login, String motDePasse, String nom) {
        this.login = login;
        this.motDePasse = motDePasse;
        this.nom = nom;
    }

    public Utilisateur(String login, String motDePasse, String nom, String photo) {
        this.login = login;
        this.motDePasse = motDePasse;
        this.nom = nom;
        this.photo = photo;
    }

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }
}