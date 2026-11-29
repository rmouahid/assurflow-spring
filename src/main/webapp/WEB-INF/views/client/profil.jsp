<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="Mon profil"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    « Mon profil ». La validation est faite par ProfilValidator : la page affiche
    ${erreurs.<champ>} sous le champ concerné et ${valeurs.<champ>} (valeurs enregistrées,
    ou valeurs saisies après une erreur). L'e-mail et le numéro client sont en lecture seule :
    il n'y a pas de champ pour les modifier.
--%>
<div class="row justify-content-center">
    <div class="col-lg-8">
        <h1 class="h3 mb-4">Mon profil</h1>

        <dl class="row mb-4">
            <dt class="col-sm-4">E-mail</dt>
            <dd class="col-sm-8"><c:out value="${client.utilisateur.email}"/>
                <span class="text-body-secondary">(ne peut pas être modifié)</span></dd>
            <dt class="col-sm-4">Numéro client</dt>
            <dd class="col-sm-8"><c:out value="${client.numeroClient}"/></dd>
        </dl>

        <form method="post" action="${ctx}/client/profil">
            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>

            <fieldset class="mb-4">
                <legend class="h5">Identité</legend>
                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label for="nom" class="form-label">Nom</label>
                        <input type="text" id="nom" name="nom" maxlength="100" required autocomplete="family-name"
                               class="form-control ${not empty erreurs.nom ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.nom)}">
                        <c:if test="${not empty erreurs.nom}">
                            <div class="invalid-feedback"><c:out value="${erreurs.nom}"/></div>
                        </c:if>
                    </div>
                    <div class="col-md-6 mb-3">
                        <label for="prenom" class="form-label">Prénom</label>
                        <input type="text" id="prenom" name="prenom" maxlength="100" required autocomplete="given-name"
                               class="form-control ${not empty erreurs.prenom ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.prenom)}">
                        <c:if test="${not empty erreurs.prenom}">
                            <div class="invalid-feedback"><c:out value="${erreurs.prenom}"/></div>
                        </c:if>
                    </div>
                </div>
                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label for="dateNaissance" class="form-label">Date de naissance</label>
                        <input type="date" id="dateNaissance" name="dateNaissance" required autocomplete="bday"
                               class="form-control ${not empty erreurs.dateNaissance ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.dateNaissance)}">
                        <c:if test="${not empty erreurs.dateNaissance}">
                            <div class="invalid-feedback"><c:out value="${erreurs.dateNaissance}"/></div>
                        </c:if>
                    </div>
                    <div class="col-md-6 mb-3">
                        <label for="telephone" class="form-label">Téléphone <span class="text-body-secondary">(facultatif)</span></label>
                        <input type="tel" id="telephone" name="telephone" maxlength="20" autocomplete="tel"
                               class="form-control ${not empty erreurs.telephone ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.telephone)}">
                        <c:if test="${not empty erreurs.telephone}">
                            <div class="invalid-feedback"><c:out value="${erreurs.telephone}"/></div>
                        </c:if>
                    </div>
                </div>
            </fieldset>

            <fieldset class="mb-4">
                <legend class="h5">Adresse</legend>
                <div class="mb-3">
                    <label for="adresse" class="form-label">Adresse</label>
                    <input type="text" id="adresse" name="adresse" maxlength="255" required autocomplete="street-address"
                           class="form-control ${not empty erreurs.adresse ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.adresse)}">
                    <c:if test="${not empty erreurs.adresse}">
                        <div class="invalid-feedback"><c:out value="${erreurs.adresse}"/></div>
                    </c:if>
                </div>
                <div class="row">
                    <div class="col-md-4 mb-3">
                        <label for="codePostal" class="form-label">Code postal</label>
                        <input type="text" id="codePostal" name="codePostal" maxlength="5" inputmode="numeric" required
                               autocomplete="postal-code"
                               class="form-control ${not empty erreurs.codePostal ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.codePostal)}">
                        <c:if test="${not empty erreurs.codePostal}">
                            <div class="invalid-feedback"><c:out value="${erreurs.codePostal}"/></div>
                        </c:if>
                    </div>
                    <div class="col-md-8 mb-3">
                        <label for="ville" class="form-label">Ville</label>
                        <input type="text" id="ville" name="ville" maxlength="100" required autocomplete="address-level2"
                               class="form-control ${not empty erreurs.ville ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.ville)}">
                        <c:if test="${not empty erreurs.ville}">
                            <div class="invalid-feedback"><c:out value="${erreurs.ville}"/></div>
                        </c:if>
                    </div>
                </div>
            </fieldset>

            <div class="d-flex align-items-center gap-3">
                <button type="submit" class="btn btn-primary">Enregistrer</button>
                <a href="${ctx}/client/profil/mot-de-passe">Changer mon mot de passe</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
