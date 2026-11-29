<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Mes contrats"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    « Mes contrats » (ClientContratController).
    ${contrats} : contrats du client ; ${renouvelables} : identifiants des contrats renouvelables ;
    ${formatDate} : format des dates.
--%>
<fmt:setLocale value="fr_FR"/>
<div class="d-flex justify-content-between align-items-center mb-4">
    <h1 class="h3 mb-0">Mes contrats</h1>
    <a class="btn btn-primary" href="${ctx}/client/contrats/demande">Demander un contrat</a>
</div>

<c:choose>
    <c:when test="${empty contrats}">
        <p>Vous n'avez pas encore de contrat.
            <a href="${ctx}/client/contrats/demande">Faire une première demande</a>.</p>
    </c:when>
    <c:otherwise>
        <div class="row row-cols-1 row-cols-md-2 row-cols-lg-3 g-4">
            <c:forEach var="contrat" items="${contrats}">
                <div class="col">
                    <div class="card h-100">
                        <div class="card-body">
                            <div class="d-flex justify-content-between align-items-start mb-2">
                                <h2 class="h5 card-title mb-0"><c:out value="${contrat.typeAssurance.nom}"/></h2>
                                <c:set var="statut" value="${contrat.statut}"/>
                                <%@ include file="/WEB-INF/views/common/_statut-contrat.jsp" %>
                            </div>
                            <p class="text-body-secondary small mb-2"><c:out value="${contrat.numero}"/></p>
                            <p class="card-text mb-1">
                                Du ${contrat.dateDebut.format(formatDate)} au ${contrat.dateFin.format(formatDate)}
                            </p>
                            <p class="card-text">
                                Prime : <fmt:formatNumber value="${contrat.prime}" minFractionDigits="2"
                                                          maxFractionDigits="2"/> € par an
                            </p>
                            <c:if test="${renouvelables.contains(contrat.id)}">
                                <p class="mb-0"><span class="badge text-bg-info">Renouvelable</span></p>
                            </c:if>
                        </div>
                        <div class="card-footer bg-transparent">
                            <a href="${ctx}/client/contrats/${contrat.id}">Voir le détail</a>
                        </div>
                    </div>
                </div>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
