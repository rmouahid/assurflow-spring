<%--
    Badge du statut d'un contrat. Avant l'inclusion : <c:set var="statut" value="${contrat.statut}"/>
--%>
<c:choose>
    <c:when test="${statut == 'EN_ATTENTE'}"><span class="badge text-bg-warning">En attente</span></c:when>
    <c:when test="${statut == 'ACTIF'}"><span class="badge text-bg-success">Actif</span></c:when>
    <c:when test="${statut == 'SUSPENDU'}"><span class="badge text-bg-secondary">Suspendu</span></c:when>
    <c:when test="${statut == 'EXPIRE'}"><span class="badge text-bg-light border">Expiré</span></c:when>
    <c:when test="${statut == 'RESILIE'}"><span class="badge text-bg-danger">Résilié</span></c:when>
    <c:otherwise><span class="badge text-bg-light border"><c:out value="${statut}"/></span></c:otherwise>
</c:choose>
