<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="Statistiques"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
Tableau de bord de l'agent (AgentStatistiqueController).
${tableau} : TableauAgent de la période affichée ; ${valeurs.du|au} : dates saisies ; ${erreur} : période
refusée (les 12 derniers mois sont alors affichés) ; ${donneesJson} : données des graphiques, déjà en JSON
échappé par le contrôleur, posées telles quelles ; ${formatDate} : format des dates.
Sans JavaScript, les chiffres clés restent lisibles : ils sont écrits en HTML.
--%>
<div class="d-flex flex-wrap justify-content-between align-items-end gap-3 mb-4">
    <div>
        <h1 class="h3 mb-1">Statistiques</h1>
        <p class="text-body-secondary mb-0">
            Du ${tableau.du.format(formatDate)} au ${tableau.au.format(formatDate)}
        </p>
    </div>
    <form method="get" action="${ctx}/agent/statistiques" class="d-flex flex-wrap align-items-end gap-2">
        <div>
            <label for="du" class="form-label small mb-1">Du</label>
            <input type="date" id="du" name="du" class="form-control" value="${fn:escapeXml(valeurs.du)}">
        </div>
        <div>
            <label for="au" class="form-label small mb-1">Au</label>
            <input type="date" id="au" name="au" class="form-control" value="${fn:escapeXml(valeurs.au)}">
        </div>
        <button type="submit" class="btn btn-primary">Afficher</button>
        <a class="btn btn-outline-secondary" href="${ctx}/agent/statistiques">12 derniers mois</a>
    </form>
</div>

<c:if test="${not empty erreur}">
    <div class="alert alert-warning" role="alert">
        <c:out value="${erreur}"/> Ce sont les 12 derniers mois qui sont affichés.
    </div>
</c:if>

<%@ include file="/WEB-INF/views/common/_graphiques-activite.jsp" %>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
