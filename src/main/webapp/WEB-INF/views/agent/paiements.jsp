<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Paiements"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<fmt:setLocale value="fr_FR"/>

<h1 class="h3 mb-3">Paiements</h1>
<form method="get" action="${ctx}/agent/paiements" class="row g-3 align-items-end mb-4">
    <div class="col-md-4">
        <label for="q" class="form-label">Référence, contrat ou client</label>
        <input type="search" class="form-control" id="q" name="q" value="${fn:escapeXml(q)}">
    </div>
    <div class="col-md-3">
        <label for="statut" class="form-label">Statut</label>
        <select class="form-select" id="statut" name="statut">
            <option value="">Tous les statuts</option>
            <option value="EN_ATTENTE" ${statut == 'EN_ATTENTE' ? 'selected' : ''}>En attente</option>
            <option value="PAYE" ${statut == 'PAYE' ? 'selected' : ''}>Payé</option>
            <option value="ANNULE" ${statut == 'ANNULE' ? 'selected' : ''}>Annulé</option>
        </select>
    </div>
    <div class="col-auto">
        <div class="form-check mb-2">
            <input class="form-check-input" type="checkbox" name="enRetard" id="en-retard" value="1"
                   ${enRetard ? 'checked' : ''}>
            <label class="form-check-label" for="en-retard">En retard uniquement</label>
        </div>
    </div>
    <div class="col-auto">
        <button class="btn btn-primary" type="submit">Filtrer</button>
        <a class="btn btn-outline-secondary" href="${ctx}/agent/paiements">Réinitialiser</a>
    </div>
</form>

<c:choose>
    <c:when test="${empty page.elements}">
        <p class="text-body-secondary">Aucune échéance trouvée.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table align-middle">
                <thead>
                <tr>
                    <th scope="col">Référence</th>
                    <th scope="col">Contrat</th>
                    <th scope="col">Client</th>
                    <th scope="col">Échéance</th>
                    <th scope="col" class="text-end">Montant</th>
                    <th scope="col">Statut</th>
                    <th scope="col">Enregistrement</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="p" items="${page.elements}">
                    <tr>
                        <td><c:out value="${p.reference}"/></td>
                        <td><a href="${ctx}/agent/contrats/${p.contrat.id}"><c:out value="${p.contrat.numero}"/></a></td>
                        <td>
                            <c:out value="${p.contrat.client.utilisateur.prenom} ${p.contrat.client.utilisateur.nom}"/>
                            <div class="text-body-secondary small"><c:out value="${p.contrat.client.numeroClient}"/></div>
                        </td>
                        <td class="text-nowrap">${p.dateEcheance.format(formatDate)}</td>
                        <td class="text-end text-nowrap">
                            <fmt:formatNumber value="${p.montant}" type="currency" currencyCode="EUR"/>
                        </td>
                        <td><%@ include file="/WEB-INF/views/agent/_paiement-statut.jsp" %></td>
                        <td><%@ include file="/WEB-INF/views/agent/_paiement-form.jsp" %></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>
<c:if test="${page.total > 0}">
    <c:set var="baseUrl" value="${ctx}/agent/paiements${filtresUrl}"/>
    <%@ include file="/WEB-INF/views/common/_pagination.jsp" %>
</c:if>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
