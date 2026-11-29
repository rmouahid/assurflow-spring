<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Contrat ${contrat.numero}"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Fiche d'un contrat, agent et admin (AgentContratController). Tout est chargé par le contrôleur :
    ${contrat} (avec client, utilisateur, type, garanties, agent, contrat d'origine) ;
    ${garanties} : garanties triées par nom ; ${echeances} : échéances par date ;
    ${sinistres} : sinistres du contrat ; ${renouvellement} : contrat qui le renouvelle, ou vide ;
    ${actions} : actions permises (ContratService.actionsPossibles) ;
    ${formatDate} : format des dates.
--%>
<fmt:setLocale value="fr_FR"/>
<p class="mb-3"><a href="${ctx}/agent/contrats">← Contrats</a></p>

<div class="d-flex flex-wrap align-items-center gap-3 mb-4">
    <h1 class="h3 mb-0">Contrat <c:out value="${contrat.numero}"/></h1>
    <c:set var="statut" value="${contrat.statut}"/>
    <%@ include file="/WEB-INF/views/common/_statut-contrat.jsp" %>
</div>

<c:if test="${not empty contrat.motifStatut}">
    <div class="alert alert-warning" role="alert">
        <strong>Motif :</strong> <c:out value="${contrat.motifStatut}"/>
    </div>
</c:if>

<div class="row g-4 mb-4">
    <div class="col-lg-8">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h5 card-title">Informations</h2>
                <dl class="row mb-0">
                    <dt class="col-sm-4">Client</dt>
                    <dd class="col-sm-8">
                        <a href="${ctx}/agent/clients/${contrat.client.id}"><c:out
                                value="${contrat.client.utilisateur.prenom} ${contrat.client.utilisateur.nom}"/></a>
                        <span class="text-body-secondary">(<c:out value="${contrat.client.numeroClient}"/>)</span>
                    </dd>
                    <dt class="col-sm-4">Type d'assurance</dt>
                    <dd class="col-sm-8"><c:out value="${contrat.typeAssurance.nom}"/></dd>
                    <dt class="col-sm-4">Période</dt>
                    <dd class="col-sm-8">Du ${contrat.dateDebut.format(formatDate)}
                        au ${contrat.dateFin.format(formatDate)}</dd>
                    <dt class="col-sm-4">Prime annuelle</dt>
                    <dd class="col-sm-8"><fmt:formatNumber value="${contrat.prime}" minFractionDigits="2"
                                                           maxFractionDigits="2"/> €</dd>
                    <dt class="col-sm-4">Fréquence de paiement</dt>
                    <dd class="col-sm-8">
                        <c:choose>
                            <c:when test="${contrat.frequencePaiement == 'MENSUELLE'}">Mensuelle</c:when>
                            <c:when test="${contrat.frequencePaiement == 'TRIMESTRIELLE'}">Trimestrielle</c:when>
                            <c:otherwise>Annuelle</c:otherwise>
                        </c:choose>
                    </dd>
                    <dt class="col-sm-4">Agent</dt>
                    <dd class="col-sm-8">
                        <c:choose>
                            <c:when test="${not empty contrat.agent}">
                                <c:out value="${contrat.agent.prenom} ${contrat.agent.nom}"/>
                            </c:when>
                            <c:when test="${contrat.statut == 'EN_ATTENTE'}"><span class="text-body-secondary">Demande du client</span></c:when>
                            <c:otherwise><span class="text-body-secondary">—</span></c:otherwise>
                        </c:choose>
                    </dd>
                    <c:if test="${not empty contrat.contratOrigine}">
                        <dt class="col-sm-4">Renouvelle</dt>
                        <dd class="col-sm-8">
                            <a href="${ctx}/agent/contrats/${contrat.contratOrigine.id}"><c:out
                                    value="${contrat.contratOrigine.numero}"/></a>
                        </dd>
                    </c:if>
                    <c:if test="${not empty renouvellement}">
                        <dt class="col-sm-4">Renouvelé par</dt>
                        <dd class="col-sm-8">
                            <a href="${ctx}/agent/contrats/${renouvellement.id}"><c:out
                                    value="${renouvellement.numero}"/></a>
                        </dd>
                    </c:if>
                </dl>
            </div>
        </div>
    </div>
    <div class="col-lg-4">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h5 card-title">Actions</h2>
                <%@ include file="/WEB-INF/views/agent/_contrat-actions.jsp" %>
            </div>
        </div>
    </div>
</div>

<h2 class="h5">Garanties</h2>
<div class="table-responsive mb-4">
    <table class="table align-middle">
        <thead>
        <tr>
            <th scope="col">Garantie</th>
            <th scope="col" class="text-end">Plafond</th>
            <th scope="col" class="text-end">Franchise</th>
            <th scope="col" class="text-end">Tarif annuel</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach var="g" items="${garanties}">
            <tr>
                <td><c:out value="${g.nom}"/></td>
                <td class="text-end text-nowrap"><fmt:formatNumber value="${g.plafond}" minFractionDigits="2"
                                                                   maxFractionDigits="2"/> €</td>
                <td class="text-end text-nowrap"><fmt:formatNumber value="${g.franchise}" minFractionDigits="2"
                                                                   maxFractionDigits="2"/> €</td>
                <td class="text-end text-nowrap"><fmt:formatNumber value="${g.tarifAnnuel}" minFractionDigits="2"
                                                                   maxFractionDigits="2"/> €</td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</div>

<h2 class="h5">Échéances</h2>
<c:choose>
    <c:when test="${empty echeances}">
        <p class="text-body-secondary mb-4">Aucune échéance : elles sont créées à l'activation du contrat.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive mb-4">
            <table class="table align-middle">
                <thead>
                <tr>
                    <th scope="col">Référence</th>
                    <th scope="col">Échéance</th>
                    <th scope="col" class="text-end">Montant</th>
                    <th scope="col">Statut</th>
                    <th scope="col">Enregistrement</th>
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
                        <td><%@ include file="/WEB-INF/views/agent/_paiement-form.jsp" %></td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </div>
    </c:otherwise>
</c:choose>

<h2 class="h5">Sinistres</h2>
<c:choose>
    <c:when test="${empty sinistres}">
        <p class="text-body-secondary">Aucun sinistre déclaré sur ce contrat.</p>
    </c:when>
    <c:otherwise>
        <div class="table-responsive">
            <table class="table align-middle">
                <thead>
                <tr>
                    <th scope="col">Numéro</th>
                    <th scope="col">Pièces justificatives</th>
                    <th scope="col">Type</th>
                    <th scope="col">Garantie</th>
                    <th scope="col">Survenu le</th>
                    <th scope="col" class="text-end">Montant estimé</th>
                    <th scope="col">Statut</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach var="s" items="${sinistres}">
                    <tr>
                        <td><a href="${ctx}/agent/sinistres/${s.id}"><c:out value="${s.numero}"/></a></td>
                        <td>
                            <c:forEach var="piece" items="${s.pieces}">
                                <div><a href="${ctx}/fichiers/${piece.id}"><c:out value="${piece.nomOriginal}"/></a></div>
                            </c:forEach>
                        </td>
                        <td><c:out value="${s.typeSinistre.libelle}"/></td>
                        <td><c:out value="${s.garantie.nom}"/></td>
                        <td class="text-nowrap">${s.dateSurvenance.format(formatDate)}</td>
                        <td class="text-end text-nowrap"><fmt:formatNumber value="${s.montantEstime}"
                                                                           minFractionDigits="2"
                                                                           maxFractionDigits="2"/> €</td>
                        <td>
                            <c:choose>
                                <c:when test="${s.statut == 'DECLARE'}"><span class="badge text-bg-info">Déclaré</span></c:when>
                                <c:when test="${s.statut == 'EN_ANALYSE'}"><span class="badge text-bg-warning">En analyse</span></c:when>
                                <c:when test="${s.statut == 'ACCEPTE'}"><span class="badge text-bg-success">Accepté</span></c:when>
                                <c:when test="${s.statut == 'REFUSE'}"><span class="badge text-bg-danger">Refusé</span></c:when>
                                <c:when test="${s.statut == 'INDEMNISE'}"><span class="badge text-bg-primary">Indemnisé</span></c:when>
                                <c:otherwise><c:out value="${s.statut}"/></c:otherwise>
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
