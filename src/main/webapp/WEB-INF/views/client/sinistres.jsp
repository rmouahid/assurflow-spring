<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Mes sinistres"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
« Mes sinistres » (SinistresClientServlet).
${sinistres} : sinistres du client avec leur contrat, du plus récent au plus ancien ;
${formatDate} : format des dates.
--%>
<fmt:setLocale value="fr_FR"/>
<div class="d-flex justify-content-between align-items-center mb-4">
    <h1 class="h3 mb-0">Mes sinistres</h1>
    <a class="btn btn-primary" href="${ctx}/client/sinistres/nouveau">Déclarer un sinistre</a>
</div>

<c:choose>
    <c:when test="${empty sinistres}">
        <p>Vous n'avez déclaré aucun sinistre.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                <tr>
                    <th scope="col">Numéro</th>
                    <th scope="col">Contrat</th>
                    <th scope="col">Type</th>
                    <th scope="col">Déclaré le</th>
                    <th scope="col" class="text-end">Montant estimé</th>
                    <th scope="col">Statut</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="s" items="${sinistres}">
                    <tr>
                        <td><a href="${ctx}/client/sinistres/${s.id}"><c:out value="${s.numero}"/></a></td>
                        <td><c:out value="${s.contrat.numero}"/></td>
                        <td><c:out value="${s.typeSinistre.libelle}"/></td>
                        <td class="text-nowrap">${s.dateDeclaration.format(formatDate)}</td>
                        <td class="text-end text-nowrap"><fmt:formatNumber value="${s.montantEstime}"
                                minFractionDigits="2" maxFractionDigits="2"/> €</td>
                        <td>
                            <c:set var="statut" value="${s.statut}"/>
                            <%@ include file="/WEB-INF/views/common/_statut-sinistre.jsp" %>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
