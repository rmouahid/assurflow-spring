<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="${titreFormulaire}"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Formulaire de contrat de l'agent (AgentContratController) : création et modification.
    ${titreFormulaire} : titre ; ${actionFormulaire} : adresse du GET et du POST (sans le contexte) ;
    ${boutonFormulaire} : libellé du bouton ; ${modification} : vrai pour modifier ${contrat}
    (le client ne change pas) ; ${garantiesSeules} : vrai pour un contrat ACTIF, où seules
    les garanties sont modifiables (les autres champs sont désactivés, donc non envoyés) ;
    ${types} : types actifs ; ${type} : type choisi (vide tant qu'aucun n'est choisi) ;
    ${garanties} : garanties proposées ; ${selection} : identifiants cochés ;
    ${retirees} : en modification, identifiants des garanties du contrat qui ne sont plus proposées ;
    ${prime} : prime annuelle calculée par ContratService, ou vide ;
    ${valeurs.<champ>} et ${erreurs.<champ>} : saisie et erreurs (numeroClient, type, garanties,
    dateDebut, dateFin, frequencePaiement).
    Le choix du type passe par un GET (?type=…) : la page se recharge sans JavaScript.
--%>
<fmt:setLocale value="fr_FR"/>
<div class="row justify-content-center">
    <div class="col-lg-8">
        <c:choose>
            <c:when test="${modification}">
                <p class="mb-3"><a href="${ctx}/agent/contrats/${contrat.id}">← Retour à la fiche</a></p>
            </c:when>
            <c:otherwise>
                <p class="mb-3"><a href="${ctx}/agent/contrats">← Contrats</a></p>
            </c:otherwise>
        </c:choose>
        <h1 class="h3 mb-4"><c:out value="${titreFormulaire}"/></h1>

        <c:if test="${garantiesSeules}">
            <div class="alert alert-info" role="status">
                Contrat actif : seules les garanties peuvent être modifiées. La prime sera recalculée et
                les échéances en attente régénérées ; les échéances déjà payées ne changent pas.
            </div>
        </c:if>

        <%-- 1. Type d'assurance : un GET recharge la page avec les garanties du type. --%>
        <c:if test="${not garantiesSeules}">
        <form method="get" action="${ctx}${actionFormulaire}" class="card card-body mb-4">
            <input type="hidden" name="numeroClient" value="${fn:escapeXml(valeurs.numeroClient)}">
            <label for="type" class="form-label">Type d'assurance</label>
            <div class="d-flex gap-2">
                <select id="type" name="type"
                        class="form-select ${not empty erreurs.type ? 'is-invalid' : ''}">
                    <option value="">Choisir…</option>
                    <c:forEach var="t" items="${types}">
                        <option value="${t.id}" ${not empty type and type.id == t.id ? 'selected' : ''}>
                            <c:out value="${t.nom}"/></option>
                    </c:forEach>
                </select>
                <button type="submit" class="btn btn-outline-primary text-nowrap">Afficher les garanties</button>
            </div>
            <c:if test="${not empty erreurs.type}">
                <div class="text-danger small mt-1"><c:out value="${erreurs.type}"/></div>
            </c:if>
        </form>
        </c:if>

        <c:choose>
            <c:when test="${empty type}">
                <p class="text-body-secondary">Choisissez un type d'assurance pour afficher ses garanties.</p>
            </c:when>
            <c:otherwise>
                <%-- 2. Le contrat. --%>
                <form method="post" action="${ctx}${actionFormulaire}" novalidate>
                    <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                    <input type="hidden" name="type" value="${type.id}">

                    <div class="mb-4">
                        <label for="numeroClient" class="form-label">Numéro client</label>
                        <input type="text" id="numeroClient" name="numeroClient" required placeholder="CLI-000001"
                               class="form-control ${not empty erreurs.numeroClient ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.numeroClient)}" ${modification ? 'disabled' : ''}>
                        <c:if test="${not empty erreurs.numeroClient}">
                            <div class="invalid-feedback"><c:out value="${erreurs.numeroClient}"/></div>
                        </c:if>
                    </div>

                    <fieldset class="mb-4">
                        <legend class="h5">Garanties : <c:out value="${type.nom}"/></legend>
                        <p class="text-body-secondary small">
                            Prix de base : <fmt:formatNumber value="${type.prixBase}" minFractionDigits="2"
                                                             maxFractionDigits="2"/> € par an, plus le tarif
                            de chaque garantie.
                        </p>
                        <c:forEach var="g" items="${garanties}">
                            <div class="form-check mb-2">
                                <input class="form-check-input ${not empty erreurs.garanties ? 'is-invalid' : ''}"
                                       type="checkbox" name="garanties" value="${g.id}" id="garantie-${g.id}"
                                    ${selection.contains(g.id) ? 'checked' : ''}>
                                <label class="form-check-label" for="garantie-${g.id}">
                                    <c:out value="${g.nom}"/>
                                    <c:if test="${retirees.contains(g.id)}">
                                        <span class="badge text-bg-secondary">plus proposée</span>
                                    </c:if>
                                    — <fmt:formatNumber value="${g.tarifAnnuel}" minFractionDigits="2"
                                                        maxFractionDigits="2"/> € par an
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

                    <div class="row">
                        <div class="col-md-4 mb-3">
                            <label for="dateDebut" class="form-label">Date de début</label>
                            <input type="date" id="dateDebut" name="dateDebut" required
                                   class="form-control ${not empty erreurs.dateDebut ? 'is-invalid' : ''}"
                                   value="${fn:escapeXml(valeurs.dateDebut)}" ${garantiesSeules ? 'disabled' : ''}>
                            <c:if test="${not empty erreurs.dateDebut}">
                                <div class="invalid-feedback"><c:out value="${erreurs.dateDebut}"/></div>
                            </c:if>
                        </div>
                        <div class="col-md-4 mb-3">
                            <label for="dateFin" class="form-label">Date de fin (facultative)</label>
                            <input type="date" id="dateFin" name="dateFin"
                                   class="form-control ${not empty erreurs.dateFin ? 'is-invalid' : ''}"
                                   value="${fn:escapeXml(valeurs.dateFin)}" ${garantiesSeules ? 'disabled' : ''}>
                            <c:if test="${not empty erreurs.dateFin}">
                                <div class="invalid-feedback"><c:out value="${erreurs.dateFin}"/></div>
                            </c:if>
                            <div class="form-text">Vide : le contrat dure un an.</div>
                        </div>
                        <div class="col-md-4 mb-3">
                            <label for="frequencePaiement" class="form-label">Fréquence de paiement</label>
                            <select id="frequencePaiement" name="frequencePaiement" required
                                    class="form-select ${not empty erreurs.frequencePaiement ? 'is-invalid' : ''}"
                                ${garantiesSeules ? 'disabled' : ''}>
                                <option value="">Choisir…</option>
                                <option value="MENSUELLE" ${valeurs.frequencePaiement == 'MENSUELLE' ? 'selected' : ''}>
                                    Mensuelle</option>
                                <option value="TRIMESTRIELLE" ${valeurs.frequencePaiement == 'TRIMESTRIELLE' ? 'selected' : ''}>
                                    Trimestrielle</option>
                                <option value="ANNUELLE" ${valeurs.frequencePaiement == 'ANNUELLE' ? 'selected' : ''}>
                                    Annuelle</option>
                            </select>
                            <c:if test="${not empty erreurs.frequencePaiement}">
                                <div class="invalid-feedback"><c:out value="${erreurs.frequencePaiement}"/></div>
                            </c:if>
                        </div>
                    </div>

                    <c:if test="${not empty prime}">
                        <div class="alert alert-secondary" role="status">
                            Prime annuelle : <strong><fmt:formatNumber value="${prime}" minFractionDigits="2"
                                                                       maxFractionDigits="2"/> €</strong>
                        </div>
                    </c:if>

                    <div class="d-flex flex-wrap gap-2">
                        <button type="submit" class="btn btn-primary"><c:out value="${boutonFormulaire}"/></button>
                        <button type="submit" name="apercu" value="oui" class="btn btn-outline-secondary">
                            Calculer la prime</button>
                    </div>
                </form>
            </c:otherwise>
        </c:choose>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
