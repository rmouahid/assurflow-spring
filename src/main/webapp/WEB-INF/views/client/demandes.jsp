<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="titre" value="Mes demandes"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>

<h1 class="h3 mb-4">Mes demandes</h1>
<form method="get" action="${ctx}/client/demandes" class="row g-2 align-items-end mb-4">
    <div class="col-sm-6 col-md-4">
        <label for="type-demande" class="form-label">Type de demande</label>
        <select id="type-demande" name="type" class="form-select">
            <option value="">Toutes les demandes</option>
            <option value="Souscription" ${typeSelectionne == 'Souscription' ? 'selected' : ''}>Souscriptions</option>
            <option value="Sinistre" ${typeSelectionne == 'Sinistre' ? 'selected' : ''}>Sinistres</option>
        </select>
    </div>
    <div class="col-auto">
        <button type="submit" class="btn btn-primary">Filtrer</button>
    </div>
</form>

<c:choose>
    <c:when test="${empty demandes}">
        <p class="text-body-secondary">Aucune demande à afficher.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table table-hover align-middle">
                <thead>
                <tr>
                    <th scope="col">Type</th>
                    <th scope="col">Numéro</th>
                    <th scope="col">Date</th>
                    <th scope="col">Statut</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="demande" items="${demandes}">
                    <tr>
                        <td><c:out value="${demande.type}"/></td>
                        <td>
                            <c:url value="${demande.lien}" var="lienDemande"/>
                            <a href="${fn:escapeXml(lienDemande)}"><c:out value="${demande.numero}"/></a>
                        </td>
                        <td class="text-nowrap"><time datetime="${demande.date}">${demande.date.format(formatDate)}</time></td>
                        <td>
                            <c:set var="statut" value="${demande.statut}"/>
                            <c:choose>
                                <c:when test="${demande.type == 'Souscription'}">
                                    <%@ include file="/WEB-INF/views/common/_statut-contrat.jsp" %>
                                </c:when>
                                <c:otherwise>
                                    <%@ include file="/WEB-INF/views/common/_statut-sinistre.jsp" %>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
