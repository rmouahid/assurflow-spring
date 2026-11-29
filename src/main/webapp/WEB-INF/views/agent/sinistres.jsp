<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Sinistres"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Liste des sinistres, agent et admin (AgentSinistreController). ${page} : la Page de sinistres ;
    ${valeurs.q|statut|type|mes} : filtres saisis ; ${filtresUrl} : filtres déjà encodés pour la pagination ;
    ${statuts}, ${types} : valeurs des filtres ; ${formatDate} : format des dates.
--%>
<fmt:setLocale value="fr_FR"/>
<h1 class="h3 mb-4">Sinistres</h1>

<form method="get" action="${ctx}/agent/sinistres" class="card card-body mb-4">
    <div class="row g-3 align-items-end">
        <div class="col-lg-4">
            <label for="q" class="form-label">Recherche</label>
            <input type="search" id="q" name="q" class="form-control" value="${fn:escapeXml(valeurs.q)}"
                   placeholder="N° de sinistre, n° de contrat ou nom du client">
        </div>
        <div class="col-sm-6 col-lg-3">
            <label for="statut" class="form-label">Statut</label>
            <select id="statut" name="statut" class="form-select">
                <option value="">Tous</option>
                <c:forEach var="st" items="${statuts}">
                    <option value="${st}" ${valeurs.statut == st.name() ? 'selected' : ''}>
                        <c:choose>
                            <c:when test="${st == 'DECLARE'}">Déclaré</c:when>
                            <c:when test="${st == 'EN_ANALYSE'}">En analyse</c:when>
                            <c:when test="${st == 'ACCEPTE'}">Accepté</c:when>
                            <c:when test="${st == 'REFUSE'}">Refusé</c:when>
                            <c:otherwise>Indemnisé</c:otherwise>
                        </c:choose>
                    </option>
                </c:forEach>
            </select>
        </div>
        <div class="col-sm-6 col-lg-3">
            <label for="type" class="form-label">Type</label>
            <select id="type" name="type" class="form-select">
                <option value="">Tous</option>
                <c:forEach var="t" items="${types}">
                    <option value="${t}" ${valeurs.type == t.name() ? 'selected' : ''}><c:out value="${t.libelle}"/></option>
                </c:forEach>
            </select>
        </div>
        <div class="col-lg-2">
            <div class="form-check mb-2">
                <input class="form-check-input" type="checkbox" id="mes" name="mes" value="1"
                       ${valeurs.mes == '1' ? 'checked' : ''}>
                <label class="form-check-label" for="mes">Mes dossiers</label>
            </div>
        </div>
    </div>
    <div class="d-flex gap-2 mt-3">
        <button type="submit" class="btn btn-primary">Rechercher</button>
        <a class="btn btn-outline-secondary" href="${ctx}/agent/sinistres">Effacer les filtres</a>
    </div>
</form>

<c:choose>
    <c:when test="${empty page.elements}">
        <p>Aucun sinistre ne correspond à la recherche.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                    <tr>
                        <th scope="col">Numéro</th>
                        <th scope="col">Client</th>
                        <th scope="col">Contrat</th>
                        <th scope="col">Type</th>
                        <th scope="col">Déclaré le</th>
                        <th scope="col" class="text-end">Montant estimé</th>
                        <th scope="col">Statut</th>
                        <th scope="col">Agent traitant</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="s" items="${page.elements}">
                        <tr>
                            <td><a href="${ctx}/agent/sinistres/${s.id}"><c:out value="${s.numero}"/></a></td>
                            <td><c:out value="${s.contrat.client.utilisateur.prenom} ${s.contrat.client.utilisateur.nom}"/></td>
                            <td><c:out value="${s.contrat.numero}"/></td>
                            <td><c:out value="${s.typeSinistre.libelle}"/></td>
                            <td class="text-nowrap">${s.dateDeclaration.format(formatDate)}</td>
                            <td class="text-end text-nowrap"><fmt:formatNumber value="${s.montantEstime}"
                                    minFractionDigits="2" maxFractionDigits="2"/> €</td>
                            <td>
                                <c:choose>
                                    <c:when test="${s.statut == 'DECLARE'}"><span class="badge text-bg-warning">Déclaré</span></c:when>
                                    <c:when test="${s.statut == 'EN_ANALYSE'}"><span class="badge text-bg-info">En analyse</span></c:when>
                                    <c:when test="${s.statut == 'ACCEPTE'}"><span class="badge text-bg-success">Accepté</span></c:when>
                                    <c:when test="${s.statut == 'REFUSE'}"><span class="badge text-bg-danger">Refusé</span></c:when>
                                    <c:otherwise><span class="badge text-bg-secondary">Indemnisé</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${empty s.agentTraitant}"><span class="text-body-secondary">—</span></c:when>
                                    <c:otherwise><c:out value="${s.agentTraitant.prenom} ${s.agentTraitant.nom}"/></c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<c:set var="baseUrl" value="${ctx}/agent/sinistres${filtresUrl}"/>
<%@ include file="/WEB-INF/views/common/_pagination.jsp" %>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
