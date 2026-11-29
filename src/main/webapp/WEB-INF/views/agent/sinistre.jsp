<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Sinistre ${sinistre.numero}"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
Fiche de traitement d'un sinistre, agent et admin (AgentSinistreController).
${sinistre} : le sinistre avec son contrat, sa garantie et ses pièces ; ${pieces} : pièces par date de dépôt ;
${piecesRequises} : documents attendus pour ce type ; ${historique} : changements de statut, du plus ancien au
plus récent ; ${commentaires} : tous les commentaires, internes compris ; ${actions} : actions possibles dans
le statut actuel ; ${maxIndemnisation} : plafond moins franchise ; ${formatDate}, ${formatDateHeure} : formats.
--%>
<fmt:setLocale value="fr_FR"/>
<c:set var="client" value="${sinistre.contrat.client}"/>
<p class="mb-3"><a href="${ctx}/agent/sinistres">← Sinistres</a></p>

<div class="d-flex flex-wrap align-items-center gap-3 mb-4">
    <h1 class="h3 mb-0">Sinistre <c:out value="${sinistre.numero}"/></h1>
    <c:set var="statut" value="${sinistre.statut}"/>
    <%@ include file="/WEB-INF/views/common/_statut-sinistre.jsp" %>
    <span class="text-body-secondary">
        <c:choose>
            <c:when test="${empty sinistre.agentTraitant}">Aucun agent n'a encore pris le dossier</c:when>
            <c:otherwise>Traité par
                <c:out value="${sinistre.agentTraitant.prenom} ${sinistre.agentTraitant.nom}"/></c:otherwise>
        </c:choose>
    </span>
</div>

<c:if test="${sinistre.statut == 'REFUSE' and not empty sinistre.motifRefus}">
    <div class="alert alert-danger" role="alert">
        <strong>Motif du refus :</strong> <c:out value="${sinistre.motifRefus}"/>
    </div>
</c:if>
<c:if test="${sinistre.statut == 'INDEMNISE' and not empty sinistre.montantIndemnisation}">
    <div class="alert alert-success" role="status">
        <strong>Indemnisation versée :</strong>
        <fmt:formatNumber value="${sinistre.montantIndemnisation}" minFractionDigits="2" maxFractionDigits="2"/> €
    </div>
</c:if>

<div class="row g-4">
    <div class="col-lg-5">
        <div class="card mb-4">
            <div class="card-body">
                <h2 class="h5 card-title">Informations</h2>
                <dl class="row mb-0">
                    <dt class="col-sm-5">Client</dt>
                    <dd class="col-sm-7"><a href="${ctx}/agent/clients/${client.id}"><c:out
                            value="${client.utilisateur.prenom} ${client.utilisateur.nom}"/></a></dd>
                    <dt class="col-sm-5">Contrat</dt>
                    <dd class="col-sm-7"><a href="${ctx}/agent/contrats/${sinistre.contrat.id}"><c:out
                            value="${sinistre.contrat.numero}"/></a></dd>
                    <dt class="col-sm-5">Type</dt>
                    <dd class="col-sm-7"><c:out value="${sinistre.typeSinistre.libelle}"/></dd>
                    <dt class="col-sm-5">Survenu le</dt>
                    <dd class="col-sm-7">${sinistre.dateSurvenance.format(formatDate)}</dd>
                    <dt class="col-sm-5">Déclaré le</dt>
                    <dd class="col-sm-7">${sinistre.dateDeclaration.format(formatDateHeure)}</dd>
                    <dt class="col-sm-5">Montant estimé</dt>
                    <dd class="col-sm-7"><fmt:formatNumber value="${sinistre.montantEstime}" minFractionDigits="2"
                            maxFractionDigits="2"/> €</dd>
                </dl>
                <h3 class="h6 mt-3">Description</h3>
                <p class="mb-0" style="white-space: pre-line"><c:out value="${sinistre.description}"/></p>
            </div>
        </div>

        <div class="card mb-4">
            <div class="card-body">
                <h2 class="h5 card-title">Garantie</h2>
                <p class="mb-2"><strong><c:out value="${sinistre.garantie.nom}"/></strong></p>
                <dl class="row mb-0">
                    <dt class="col-sm-5">Plafond</dt>
                    <dd class="col-sm-7"><fmt:formatNumber value="${sinistre.garantie.plafond}" minFractionDigits="2"
                            maxFractionDigits="2"/> €</dd>
                    <dt class="col-sm-5">Franchise</dt>
                    <dd class="col-sm-7"><fmt:formatNumber value="${sinistre.garantie.franchise}" minFractionDigits="2"
                            maxFractionDigits="2"/> €</dd>
                    <dt class="col-sm-5">Indemnisation max.</dt>
                    <dd class="col-sm-7"><fmt:formatNumber value="${maxIndemnisation}" minFractionDigits="2"
                            maxFractionDigits="2"/> €</dd>
                </dl>
            </div>
        </div>

        <div class="card mb-4">
            <div class="card-body">
                <h2 class="h5 card-title">Pièces justificatives</h2>
                <c:choose>
                    <c:when test="${empty pieces}">
                        <p class="text-body-secondary mb-3">Le client n'a déposé aucune pièce.</p>
                    </c:when>
                    <c:otherwise>
                        <ul class="list-unstyled mb-3">
                            <c:forEach var="piece" items="${pieces}">
                                <li class="d-flex justify-content-between gap-3 mb-1">
                                    <a href="${ctx}/fichiers/${piece.id}" target="_blank" rel="noopener"><c:out
                                            value="${piece.nomOriginal}"/></a>
                                    <span class="small text-body-secondary text-nowrap">
                                        ${piece.dateDepot.format(formatDate)}</span>
                                </li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
                <h3 class="h6">Documents attendus</h3>
                <c:choose>
                    <c:when test="${empty piecesRequises}">
                        <p class="small text-body-secondary mb-0">Aucun document particulier pour ce type.</p>
                    </c:when>
                    <c:otherwise>
                        <ul class="small mb-0">
                            <c:forEach var="p" items="${piecesRequises}">
                                <li><c:out value="${p.libelle}"/></li>
                            </c:forEach>
                        </ul>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>

    <div class="col-lg-7">
        <div class="card mb-4">
            <div class="card-body">
                <h2 class="h5 card-title">Traitement</h2>
                <c:if test="${empty actions}">
                    <p class="text-body-secondary mb-0">Dossier clos : plus aucune action possible.</p>
                </c:if>
                <c:if test="${actions.contains('prendre')}">
                    <form method="post" action="${ctx}/agent/sinistres/${sinistre.id}/prendre" class="mb-0">
                        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                        <p class="mb-2">Le sinistre attend qu'un agent le prenne en charge.</p>
                        <button type="submit" class="btn btn-primary">Prendre en charge</button>
                    </form>
                </c:if>
                <c:if test="${actions.contains('accepter')}">
                    <form method="post" action="${ctx}/agent/sinistres/${sinistre.id}/accepter" class="mb-3">
                        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                        <button type="submit" class="btn btn-success">Accepter le sinistre</button>
                    </form>
                </c:if>
                <c:if test="${actions.contains('refuser')}">
                    <form method="post" action="${ctx}/agent/sinistres/${sinistre.id}/refuser" class="mb-0">
                        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                        <label for="motif" class="form-label">Motif du refus <span class="text-body-secondary small">
                            (visible par le client)</span></label>
                        <textarea id="motif" name="motif" rows="2" maxlength="500" class="form-control mb-2"
                                  required></textarea>
                        <button type="submit" class="btn btn-outline-danger">Refuser le sinistre</button>
                    </form>
                </c:if>
                <c:if test="${actions.contains('indemniser')}">
                    <form method="post" action="${ctx}/agent/sinistres/${sinistre.id}/indemniser" class="mb-0">
                        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                        <label for="montant" class="form-label">Montant de l'indemnisation (€)</label>
                        <div class="d-flex flex-wrap gap-2 align-items-start">
                            <input type="text" inputmode="decimal" id="montant" name="montant"
                                   class="form-control w-auto" placeholder="1250,00" required>
                            <button type="submit" class="btn btn-primary">Indemniser</button>
                        </div>
                        <div class="form-text">Au plus
                            <fmt:formatNumber value="${maxIndemnisation}" minFractionDigits="2"
                                    maxFractionDigits="2"/> € (plafond moins franchise).</div>
                    </form>
                </c:if>
            </div>
        </div>

        <h2 class="h5">Chronologie</h2>
        <ul class="list-unstyled mb-4">
            <c:forEach var="ligne" items="${historique}">
                <li class="mb-2">
                    <span class="small text-body-secondary">${ligne.dateChangement.format(formatDateHeure)}
                        — <c:out value="${ligne.auteur.prenom} ${ligne.auteur.nom}"/></span>
                    <br>
                    <c:set var="statut" value="${ligne.nouveauStatut}"/>
                    <%@ include file="/WEB-INF/views/common/_statut-sinistre.jsp" %>
                    <c:if test="${not empty ligne.commentaire}">
                        <span class="ms-1"><c:out value="${ligne.commentaire}"/></span>
                    </c:if>
                </li>
            </c:forEach>
        </ul>

        <h2 class="h5">Commentaires</h2>
        <c:if test="${empty commentaires}">
            <p class="text-body-secondary">Aucun commentaire pour l'instant.</p>
        </c:if>
        <c:forEach var="msg" items="${commentaires}">
            <div class="card mb-2">
                <div class="card-body py-2">
                    <p class="small text-body-secondary mb-1">
                        <c:out value="${msg.auteur.prenom} ${msg.auteur.nom}"/>,
                        le ${msg.dateCreation.format(formatDateHeure)}
                        <c:choose>
                            <c:when test="${msg.visibleClient}">
                                <span class="badge text-bg-info ms-1">visible du client</span></c:when>
                            <c:otherwise><span class="badge text-bg-secondary ms-1">interne</span></c:otherwise>
                        </c:choose>
                    </p>
                    <p class="mb-0" style="white-space: pre-line"><c:out value="${msg.contenu}"/></p>
                </div>
            </div>
        </c:forEach>

        <form method="post" action="${ctx}/agent/sinistres/${sinistre.id}/commenter" class="card card-body mt-3">
            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
            <label for="contenu" class="form-label">Ajouter un commentaire</label>
            <textarea id="contenu" name="contenu" rows="3" maxlength="2000" class="form-control mb-2"
                      required></textarea>
            <div class="form-check mb-3">
                <input class="form-check-input" type="checkbox" id="visibleClient" name="visibleClient" value="1">
                <label class="form-check-label" for="visibleClient">Visible par le client</label>
            </div>
            <div>
                <button type="submit" class="btn btn-outline-primary">Ajouter le commentaire</button>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
