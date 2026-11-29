<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Nouvelle demande de contrat"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Demande de souscription, étape 2 (ClientContratController).
    ${type} : type choisi ; ${garanties} : ses garanties actives ; ${selection} : identifiants cochés ;
    ${valeurs.<champ>} et ${erreurs.<champ>} : saisie et erreurs ;
    ${primeEstimee} : prime calculée par le service, présente quand la saisie est valide.
    « Estimer la prime » renvoie le formulaire avec la prime ; « Confirmer » crée la demande si la prime
    affichée (renvoyée dans primeAffichee) est toujours celle de la saisie, sinon réaffiche la nouvelle.
--%>
<fmt:setLocale value="fr_FR"/>
<div class="row justify-content-center">
    <div class="col-lg-8">
        <h1 class="h3 mb-1">Nouvelle demande : <c:out value="${type.nom}"/></h1>
        <p class="text-body-secondary mb-4">
            Étape 2 sur 2 : choisissez vos garanties.
            <a href="${ctx}/client/contrats/demande">Changer de type d'assurance</a>
        </p>

        <c:if test="${not empty erreurs.formulaire}">
            <div class="alert alert-danger" role="alert"><c:out value="${erreurs.formulaire}"/></div>
        </c:if>

        <form method="post" action="${ctx}/client/contrats/demande">
            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
            <input type="hidden" name="type" value="${type.id}">

            <fieldset class="mb-4">
                <legend class="h5">Garanties</legend>
                <p class="text-body-secondary">
                    Prix de base : <fmt:formatNumber value="${type.prixBase}" minFractionDigits="2"
                                                     maxFractionDigits="2"/> € par an, plus le tarif de chaque garantie.
                </p>
                <c:forEach var="g" items="${garanties}">
                    <div class="form-check mb-2">
                        <input class="form-check-input ${not empty erreurs.garanties ? 'is-invalid' : ''}"
                               type="checkbox" name="garanties" value="${g.id}" id="garantie-${g.id}"
                            ${selection.contains(g.id) ? 'checked' : ''}>
                        <label class="form-check-label" for="garantie-${g.id}">
                            <strong><c:out value="${g.nom}"/></strong>
                            — <fmt:formatNumber value="${g.tarifAnnuel}" minFractionDigits="2"
                                                maxFractionDigits="2"/> € par an
                            <br><span class="text-body-secondary small"><c:out value="${g.description}"/></span>
                        </label>
                    </div>
                </c:forEach>
                <c:if test="${empty garanties}">
                    <p>Aucune garantie n'est proposée pour ce type d'assurance.</p>
                </c:if>
                <c:if test="${not empty erreurs.garanties}">
                    <div class="text-danger small"><c:out value="${erreurs.garanties}"/></div>
                </c:if>
            </fieldset>

            <fieldset class="mb-4">
                <legend class="h5">Contrat</legend>
                <div class="row">
                    <div class="col-md-6 mb-3">
                        <label for="dateDebut" class="form-label">Date de début</label>
                        <input type="date" id="dateDebut" name="dateDebut" required min="${aujourdhui}"
                               class="form-control ${not empty erreurs.dateDebut ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.dateDebut)}">
                        <c:if test="${not empty erreurs.dateDebut}">
                            <div class="invalid-feedback"><c:out value="${erreurs.dateDebut}"/></div>
                        </c:if>
                        <div class="form-text">Le contrat dure un an.</div>
                    </div>
                    <div class="col-md-6 mb-3">
                        <label for="frequencePaiement" class="form-label">Fréquence de paiement</label>
                        <select id="frequencePaiement" name="frequencePaiement" required
                                class="form-select ${not empty erreurs.frequencePaiement ? 'is-invalid' : ''}">
                            <option value="">Choisir…</option>
                            <option value="MENSUELLE" ${valeurs.frequencePaiement == 'MENSUELLE' ? 'selected' : ''}>
                                Mensuelle (12 échéances)</option>
                            <option value="TRIMESTRIELLE" ${valeurs.frequencePaiement == 'TRIMESTRIELLE' ? 'selected' : ''}>
                                Trimestrielle (4 échéances)</option>
                            <option value="ANNUELLE" ${valeurs.frequencePaiement == 'ANNUELLE' ? 'selected' : ''}>
                                Annuelle (1 échéance)</option>
                        </select>
                        <c:if test="${not empty erreurs.frequencePaiement}">
                            <div class="invalid-feedback"><c:out value="${erreurs.frequencePaiement}"/></div>
                        </c:if>
                    </div>
                </div>
            </fieldset>

            <c:if test="${not empty primeEstimee}">
                <input type="hidden" name="primeAffichee" value="${primeEstimee}">
                <div class="alert alert-info" role="status">
                    Prime estimée : <strong><fmt:formatNumber value="${primeEstimee}" minFractionDigits="2"
                                                              maxFractionDigits="2"/> € par an</strong>.
                    Votre demande sera étudiée par un agent avant l'activation du contrat.
                </div>
            </c:if>

            <div class="d-flex gap-3">
                <button type="submit" name="action" value="estimer"
                        class="btn ${empty primeEstimee ? 'btn-primary' : 'btn-outline-primary'}">
                    Estimer la prime</button>
                <c:if test="${not empty primeEstimee}">
                    <button type="submit" name="action" value="confirmer" class="btn btn-primary">
                        Confirmer la demande</button>
                </c:if>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
