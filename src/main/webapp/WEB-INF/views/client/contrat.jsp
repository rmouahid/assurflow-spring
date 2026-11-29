<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Contrat ${contrat.numero}"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Fiche d'un contrat du client (ClientContratController).
    ${contrat} : le contrat, avec son type et ses garanties ; ${garanties} : ses garanties triées par nom ;
    ${echeances} : ses échéances par date ; ${renouvelable} : vrai si le contrat peut être renouvelé ;
    ${formatDate} : format des dates.
--%>
<fmt:setLocale value="fr_FR"/>
<p class="mb-3"><a href="${ctx}/client/contrats">← Mes contrats</a></p>

<div class="d-flex align-items-center gap-3 mb-4">
    <h1 class="h3 mb-0"><c:out value="${contrat.typeAssurance.nom}"/></h1>
    <c:set var="statut" value="${contrat.statut}"/>
    <%@ include file="/WEB-INF/views/common/_statut-contrat.jsp" %>
    <c:if test="${renouvelable}"><span class="badge text-bg-info">Renouvelable</span></c:if>
</div>

<c:if test="${(contrat.statut == 'RESILIE' or contrat.statut == 'SUSPENDU') and not empty contrat.motifStatut}">
    <div class="alert ${contrat.statut == 'RESILIE' ? 'alert-danger' : 'alert-warning'}" role="alert">
        <strong>Motif :</strong> <c:out value="${contrat.motifStatut}"/>
    </div>
</c:if>

<div class="row g-4">
    <div class="col-lg-5">
        <div class="card">
            <div class="card-body">
                <h2 class="h5 card-title">Contrat</h2>
                <dl class="row mb-0">
                    <dt class="col-sm-5">Numéro</dt>
                    <dd class="col-sm-7"><c:out value="${contrat.numero}"/></dd>
                    <dt class="col-sm-5">Période</dt>
                    <dd class="col-sm-7">Du ${contrat.dateDebut.format(formatDate)}
                        au ${contrat.dateFin.format(formatDate)}</dd>
                    <dt class="col-sm-5">Prime annuelle</dt>
                    <dd class="col-sm-7"><fmt:formatNumber value="${contrat.prime}" minFractionDigits="2"
                                                           maxFractionDigits="2"/> €</dd>
                    <dt class="col-sm-5">Paiement</dt>
                    <dd class="col-sm-7">
                        <c:choose>
                            <c:when test="${contrat.frequencePaiement == 'MENSUELLE'}">Mensuel</c:when>
                            <c:when test="${contrat.frequencePaiement == 'TRIMESTRIELLE'}">Trimestriel</c:when>
                            <c:otherwise>Annuel</c:otherwise>
                        </c:choose>
                    </dd>
                </dl>
            </div>
        </div>
    </div>

    <div class="col-lg-7">
        <h2 class="h5">Garanties souscrites</h2>
        <div class="table-responsive">
            <table class="table align-middle">
                <thead>
                <tr>
                    <th scope="col">Garantie</th>
                    <th scope="col" class="text-end">Plafond</th>
                    <th scope="col" class="text-end">Franchise</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="g" items="${garanties}">
                    <tr>
                        <td>
                            <strong><c:out value="${g.nom}"/></strong>
                            <br><span class="text-body-secondary small"><c:out value="${g.description}"/></span>
                        </td>
                        <td class="text-end text-nowrap"><fmt:formatNumber value="${g.plafond}" minFractionDigits="2"
                                                                           maxFractionDigits="2"/> €</td>
                        <td class="text-end text-nowrap"><fmt:formatNumber value="${g.franchise}" minFractionDigits="2"
                                                                           maxFractionDigits="2"/> €</td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </div>
</div>
<h2 class="h5 mt-4">Échéances</h2>
<c:choose>
    <c:when test="${empty echeances}">
        <p class="text-body-secondary">Aucune échéance : elles sont créées à l'activation du contrat.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table align-middle">
                <thead>
                <tr>
                    <th scope="col">Référence</th>
                    <th scope="col">Échéance</th>
                    <th scope="col" class="text-end">Montant</th>
                    <th scope="col">Statut</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="p" items="${echeances}">
                    <tr>
                        <td><c:out value="${p.reference}"/></td>
                        <td class="text-nowrap">${p.dateEcheance.format(formatDate)}</td>
                        <td class="text-end text-nowrap"><fmt:formatNumber value="${p.montant}" minFractionDigits="2"
                                                                           maxFractionDigits="2"/> €</td>
                        <td><%@ include file="/WEB-INF/views/agent/_paiement-statut.jsp" %></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
