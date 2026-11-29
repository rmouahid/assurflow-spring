<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Contrats"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Recherche des contrats, agent et admin (AgentContratController).
    ${page} : la Page de contrats ; ${valeurs.<filtre>} : filtres saisis (q, type, statut, du, au) ;
    ${filtresUrl} : « ?q=…&… » déjà encodé, pour la pagination ; ${types}, ${statuts} : listes des filtres ;
    ${formatDate} : format des dates.
--%>
<fmt:setLocale value="fr_FR"/>
<div class="d-flex justify-content-between align-items-center mb-4">
    <h1 class="h3 mb-0">Contrats</h1>
    <a class="btn btn-primary" href="${ctx}/agent/contrats/nouveau">Nouveau contrat</a>
</div>

<form method="get" action="${ctx}/agent/contrats" class="card card-body mb-4">
    <div class="row g-3 align-items-end">
        <div class="col-lg-4">
            <label for="q" class="form-label">Recherche</label>
            <input type="search" id="q" name="q" class="form-control" value="${fn:escapeXml(valeurs.q)}"
                   placeholder="N° de contrat, n° client, nom ou prénom">
        </div>
        <div class="col-sm-6 col-lg-2">
            <label for="type" class="form-label">Type</label>
            <select id="type" name="type" class="form-select">
                <option value="">Tous</option>
                <c:forEach var="t" items="${types}">
                    <option value="${t.id}" ${valeurs.type == t.id.toString() ? 'selected' : ''}>
                        <c:out value="${t.nom}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="col-sm-6 col-lg-2">
            <label for="statut" class="form-label">Statut</label>
            <select id="statut" name="statut" class="form-select">
                <option value="">Tous</option>
                <c:forEach var="s" items="${statuts}">
                    <option value="${s}" ${valeurs.statut == s.name() ? 'selected' : ''}>
                        <c:choose>
                            <c:when test="${s == 'EN_ATTENTE'}">En attente</c:when>
                            <c:when test="${s == 'ACTIF'}">Actif</c:when>
                            <c:when test="${s == 'SUSPENDU'}">Suspendu</c:when>
                            <c:when test="${s == 'EXPIRE'}">Expiré</c:when>
                            <c:when test="${s == 'RESILIE'}">Résilié</c:when>
                            <c:otherwise><c:out value="${s}"/></c:otherwise>
                        </c:choose>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div class="col-sm-6 col-lg-2">
            <label for="du" class="form-label">Début du</label>
            <input type="date" id="du" name="du" class="form-control" value="${fn:escapeXml(valeurs.du)}">
        </div>
        <div class="col-sm-6 col-lg-2">
            <label for="au" class="form-label">au</label>
            <input type="date" id="au" name="au" class="form-control" value="${fn:escapeXml(valeurs.au)}">
        </div>
    </div>
    <div class="d-flex gap-2 mt-3">
        <button type="submit" class="btn btn-primary">Rechercher</button>
        <a class="btn btn-outline-secondary" href="${ctx}/agent/contrats">Effacer les filtres</a>
    </div>
</form>

<c:choose>
    <c:when test="${empty page.elements}">
        <p>Aucun contrat ne correspond à la recherche.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                <tr>
                    <th scope="col">Numéro</th>
                    <th scope="col">Client</th>
                    <th scope="col">Type</th>
                    <th scope="col">Statut</th>
                    <th scope="col">Début</th>
                    <th scope="col">Fin</th>
                    <th scope="col" class="text-end">Prime</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="contrat" items="${page.elements}">
                    <tr>
                        <td><a href="${ctx}/agent/contrats/${contrat.id}"><c:out value="${contrat.numero}"/></a></td>
                        <td>
                            <c:out value="${contrat.client.utilisateur.prenom} ${contrat.client.utilisateur.nom}"/>
                            <br><span class="text-body-secondary small"><c:out value="${contrat.client.numeroClient}"/></span>
                        </td>
                        <td><c:out value="${contrat.typeAssurance.nom}"/></td>
                        <td>
                            <c:set var="statut" value="${contrat.statut}"/>
                            <%@ include file="/WEB-INF/views/common/_statut-contrat.jsp" %>
                        </td>
                        <td class="text-nowrap">${contrat.dateDebut.format(formatDate)}</td>
                        <td class="text-nowrap">${contrat.dateFin.format(formatDate)}</td>
                        <td class="text-end text-nowrap"><fmt:formatNumber value="${contrat.prime}" minFractionDigits="2"
                                                                           maxFractionDigits="2"/> €</td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<c:set var="baseUrl" value="${ctx}/agent/contrats${filtresUrl}"/>
<%@ include file="/WEB-INF/views/common/_pagination.jsp" %>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
