<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="Créer un compte"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Formulaire d'inscription. Toute la validation est faite par InscriptionValidator :
    la page ne fait qu'afficher ${erreurs.<champ>} sous le champ concerné et
    réafficher ${valeurs.<champ>} (jamais les mots de passe).
--%>
<div class="row justify-content-center">
    <div class="col-lg-8">
        <h1 class="h3 mb-4">Créer un compte client</h1>

        <form method="post" action="${ctx}/inscription">
            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>

            <fieldset class="mb-4">
                <legend class="h5">Connexion</legend>
                <div class="mb-3">
                    <label for="email" class="form-label">E-mail</label>
                    <input type="email" id="email" name="email" maxlength="255" required autocomplete="email"
                           class="form-control ${not empty erreurs.email ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.email)}">
                    <c:if test="${not empty erreurs.email}">
                        <div class="invalid-feedback"><c:out value="${erreurs.email}"/></div>
                    </c:if>
                </div>
                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label for="motDePasse" class="form-label">Mot de passe</label>
                        <input type="password" id="motDePasse" name="motDePasse" required autocomplete="new-password"
                               class="form-control ${not empty erreurs.motDePasse ? 'is-invalid' : ''}"
                               aria-describedby="aide-mot-de-passe">
                        <c:choose>
                            <c:when test="${not empty erreurs.motDePasse}">
                                <div class="invalid-feedback"><c:out value="${erreurs.motDePasse}"/></div>
                            </c:when>
                            <c:otherwise>
                                <div id="aide-mot-de-passe" class="form-text">
                                    Au moins 8 caractères, dont une lettre et un chiffre.
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    <div class="col-md-6 mb-3">
                        <label for="confirmation" class="form-label">Confirmation du mot de passe</label>
                        <input type="password" id="confirmation" name="confirmation" required autocomplete="new-password"
                               class="form-control ${not empty erreurs.confirmation ? 'is-invalid' : ''}">
                        <c:if test="${not empty erreurs.confirmation}">
                            <div class="invalid-feedback"><c:out value="${erreurs.confirmation}"/></div>
                        </c:if>
                    </div>
                </div>
            </fieldset>

            <fieldset class="mb-4">
                <legend class="h5">Identité</legend>
                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label for="prenom" class="form-label">Prénom</label>
                        <input type="text" id="prenom" name="prenom" maxlength="100" required autocomplete="given-name"
                               class="form-control ${not empty erreurs.prenom ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.prenom)}">
                        <c:if test="${not empty erreurs.prenom}">
                            <div class="invalid-feedback"><c:out value="${erreurs.prenom}"/></div>
                        </c:if>
                    </div>
                    <div class="col-md-6 mb-3">
                        <label for="nom" class="form-label">Nom</label>
                        <input type="text" id="nom" name="nom" maxlength="100" required autocomplete="family-name"
                               class="form-control ${not empty erreurs.nom ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.nom)}">
                        <c:if test="${not empty erreurs.nom}">
                            <div class="invalid-feedback"><c:out value="${erreurs.nom}"/></div>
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
                <button type="submit" class="btn btn-primary">Créer mon compte</button>
                <a href="${ctx}/connexion">J'ai déjà un compte</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
