package com.assurflow.web.form;

/** Messages et formats partagés par les formulaires (mêmes textes que la version J2EE). */
public final class Regles {

    private Regles() {
    }

    public static final String EMAIL_OBLIGATOIRE = "L'e-mail est obligatoire.";
    public static final String EMAIL_INVALIDE = "L'e-mail n'est pas valide.";
    /** Vide accepté : l'absence est signalée par {@code @NotBlank}, pour un seul message. */
    public static final String FORMAT_EMAIL = "^\\s*$|^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    public static final String MOT_DE_PASSE =
            "Le mot de passe doit contenir au moins 8 caractères, dont une lettre et un chiffre.";
    public static final String FORMAT_MOT_DE_PASSE = "^(?=.*\\p{L})(?=.*\\d).{8,}$";

    public static final String NOM = "Le nom est obligatoire.";
    public static final String PRENOM = "Le prénom est obligatoire.";
    public static final String TELEPHONE = "Le numéro de téléphone n'est pas valide.";
    /** Téléphone facultatif : vide accepté. */
    public static final String FORMAT_TELEPHONE = "^\\s*$|^[0-9 +.-]{6,20}$";
    public static final String ADRESSE = "L'adresse est obligatoire.";
    public static final String CODE_POSTAL = "Le code postal doit contenir 5 chiffres.";
    public static final String FORMAT_CODE_POSTAL = "^[0-9]{5}$";
    public static final String VILLE = "La ville est obligatoire.";
    public static final String DATE_NAISSANCE = "La date de naissance n'est pas valide.";

    public static final String ROLE_OBLIGATOIRE = "Le rôle est obligatoire.";
    public static final String ROLE_INVALIDE = "Le rôle choisi n'est pas valide.";

    public static final String CODE = "Le code doit contenir de 2 à 30 lettres majuscules ou « _ ».";
    /** Code facultatif à la création : généré depuis le nom s'il est vide. */
    public static final String FORMAT_CODE = "^\\s*$|^[A-Z_]{2,30}$";
    public static final String PLAFOND = "Le plafond doit être positif.";
    public static final String FRANCHISE = "La franchise doit être positive et inférieure au plafond.";
    public static final String TARIF = "Le tarif annuel doit être positif.";
    public static final String PRIX_BASE = "Le prix de base doit être positif.";
    public static final String GARANTIES = "Choisissez au moins une garantie.";

    public static final String CLIENT = "Le client est obligatoire.";
    public static final String TYPE_ASSURANCE = "Le type d'assurance est obligatoire.";

    public static final String ANCIEN_OBLIGATOIRE = "L'ancien mot de passe est obligatoire.";
    public static final String NOUVEAU_IDENTIQUE = "Le nouveau mot de passe doit être différent de l'ancien.";
}
