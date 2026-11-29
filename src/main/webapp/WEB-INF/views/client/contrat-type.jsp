<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Nouvelle demande de contrat"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Demande de souscription, étape 1 : choix du type d'assurance.
    ${types} : types d'assurance actifs (ClientContratController).
--%>
<fmt:setLocale value="fr_FR"/>
<h1 class="h3 mb-1">Nouvelle demande de contrat</h1>
<p class="text-body-secondary mb-4">Étape 1 sur 2 : choisissez le type d'assurance.</p>

<c:choose>
    <c:when test="${empty types}">
        <p>Aucun type d'assurance n'est proposé pour le moment.</p>
    </c:when>
    <c:otherwise>
        <div class="row row-cols-1 row-cols-md-2 row-cols-lg-3 g-4">
            <c:forEach var="t" items="${types}">
                <div class="col">
                    <div class="card h-100">
                        <div class="card-body d-flex flex-column">
                            <h2 class="h5 card-title"><c:out value="${t.nom}"/></h2>
                            <p class="card-text flex-grow-1"><c:out value="${t.description}"/></p>
                            <p class="card-text text-body-secondary">
                                À partir de <fmt:formatNumber value="${t.prixBase}" minFractionDigits="2"
                                                              maxFractionDigits="2"/> € par an
                            </p>
                            <a class="btn btn-primary" href="${ctx}/client/contrats/demande?type=${t.id}">Choisir</a>
                        </div>
                    </div>
                </div>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
