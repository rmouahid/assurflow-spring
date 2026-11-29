<%--
    Pagination d'une liste : « Précédent », « Page X sur Y », « Suivant » et le nombre de résultats.
    Aucun calcul ici : tout vient de la Page (voir com.assurflow.util.Page).

    À inclure sous la liste, après avoir posé :
      page     la Page affichée (attribut de requête posé par la servlet) ;
      baseUrl  l'adresse de la liste avec ses filtres DÉJÀ ENCODÉS (URLEncoder), sans le paramètre page.
               Les filtres sont ainsi conservés en changeant de page.

        <c:set var="baseUrl" value="${ctx}/agent/contrats?q=${q}&statut=${statut}"/>
        <%@ include file="/WEB-INF/views/common/_pagination.jsp" %>

    Sans filtre, baseUrl est simplement ${ctx}/agent/contrats.
--%>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="_paginationSep" value="${fn:contains(baseUrl, '?') ? '&amp;' : '?'}"/>
<nav aria-label="Pagination" class="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3">
    <span class="text-muted">
        <c:out value="${page.total}"/> résultat<c:if test="${page.total > 1}">s</c:if>
    </span>
    <ul class="pagination mb-0">
        <c:choose>
            <c:when test="${page.premiere}">
                <li class="page-item disabled"><span class="page-link">Précédent</span></li>
            </c:when>
            <c:otherwise>
                <li class="page-item">
                    <a class="page-link" href="${fn:escapeXml(baseUrl)}${_paginationSep}page=${page.numeroPrecedent}">Précédent</a>
                </li>
            </c:otherwise>
        </c:choose>
        <li class="page-item disabled">
            <span class="page-link">Page <c:out value="${page.numeroAffiche}"/> sur <c:out value="${page.nombrePages}"/></span>
        </li>
        <c:choose>
            <c:when test="${page.derniere}">
                <li class="page-item disabled"><span class="page-link">Suivant</span></li>
            </c:when>
            <c:otherwise>
                <li class="page-item">
                    <a class="page-link" href="${fn:escapeXml(baseUrl)}${_paginationSep}page=${page.numeroSuivant}">Suivant</a>
                </li>
            </c:otherwise>
        </c:choose>
    </ul>
</nav>
