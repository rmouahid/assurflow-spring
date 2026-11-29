<%--
Badge du statut d'un sinistre. Avant l'inclusion : <c:set var="statut" value="${sinistre.statut}"/>
--%>
<c:choose>
    <c:when test="${statut == 'DECLARE'}"><span class="badge text-bg-warning">Déclaré</span></c:when>
    <c:when test="${statut == 'EN_ANALYSE'}"><span class="badge text-bg-info">En analyse</span></c:when>
    <c:when test="${statut == 'ACCEPTE'}"><span class="badge text-bg-success">Accepté</span></c:when>
    <c:when test="${statut == 'REFUSE'}"><span class="badge text-bg-danger">Refusé</span></c:when>
    <c:when test="${statut == 'INDEMNISE'}"><span class="badge text-bg-secondary">Indemnisé</span></c:when>
    <c:otherwise><span class="badge text-bg-light border"><c:out value="${statut}"/></span></c:otherwise>
</c:choose>
