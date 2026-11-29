<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Sinistre ${sinistre.numero}"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
Suivi d'un sinistre du client (SinistresClientServlet).
${sinistre} : le sinistre avec son contrat, sa garantie et ses pièces ; ${historique} : changements de
statut, du plus ancien au plus récent ; ${commentaires} : commentaires visibles du client, jamais les
commentaires internes ; ${pieces} : pièces par date de dépôt ; ${piecesRequises} : documents à fournir ;
${ajoutPossible}, ${piecesRestantes} : ajout de pièces ; ${formatDate}, ${formatDateHeure} : formats.
--%>
<fmt:setLocale value="fr_FR"/>
<p class="mb-3"><a href="${ctx}/client/sinistres">← Mes sinistres</a></p>

<div class="d-flex align-items-center gap-3 mb-4">
    <h1 class="h3 mb-0">Sinistre <c:out value="${sinistre.numero}"/></h1>
    <c:set var="statut" value="${sinistre.statut}"/>
    <%@ include file="/WEB-INF/views/common/_statut-sinistre.jsp" %>
</div>

<c:if test="${sinistre.statut == 'REFUSE' and not empty sinistre.motifRefus}">
    <div class="alert alert-danger" role="alert">
        <strong>Motif du refus :</strong> <c:out value="${sinistre.motifRefus}"/>
    </div>
</c:if>
<c:if test="${sinistre.statut == 'INDEMNISE' and not empty sinistre.montantIndemnisation}">
    <div class="alert alert-success" role="status">
        <strong>Montant de l'indemnisation :</strong>
        <fmt:formatNumber value="${sinistre.montantIndemnisation}" minFractionDigits="2" maxFractionDigits="2"/> €
    </div>
</c:if>

<div class="row g-4">
    <div class="col-lg-5">
        <div class="card mb-4">
            <div class="card-body">
                <h2 class="h5 card-title">Informations</h2>
                <dl class="row mb-0">
                    <dt class="col-sm-5">Contrat</dt>
                    <dd class="col-sm-7"><a href="${ctx}/client/contrats/${sinistre.contrat.id}"><c:out
                            value="${sinistre.contrat.numero}"/></a></dd>
                    <dt class="col-sm-5">Garantie</dt>
                    <dd class="col-sm-7"><c:out value="${sinistre.garantie.nom}"/></dd>
                    <dt class="col-sm-5">Type</dt>
                    <dd class="col-sm-7"><c:out value="${sinistre.typeSinistre.libelle}"/></dd>
                    <dt class="col-sm-5">Survenu le</dt>
                    <dd class="col-sm-7">${sinistre.dateSurvenance.format(formatDate)}</dd>
                    <dt class="col-sm-5">Déclaré le</dt>
                    <dd class="col-sm-7">${sinistre.dateDeclaration.format(formatDate)}</dd>
                    <dt class="col-sm-5">Montant estimé</dt>
                    <dd class="col-sm-7"><fmt:formatNumber value="${sinistre.montantEstime}" minFractionDigits="2"
                            maxFractionDigits="2"/> €</dd>
                </dl>
                <h3 class="h6 mt-3">Description</h3>
                <p class="mb-0" style="white-space: pre-line"><c:out value="${sinistre.description}"/></p>
            </div>
        </div>

        <div class="card">
            <div class="card-body">
                <h2 class="h5 card-title">Documents à fournir</h2>
                <c:choose>
                    <c:when test="${empty piecesRequises}">
                        <p class="mb-0 text-body-secondary">Aucun document particulier n'est demandé.</p>
                    </c:when>
                    <c:otherwise>
                        <ul class="mb-0">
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
        <h2 class="h5">Pièces justificatives</h2>
        <c:choose>
            <c:when test="${empty pieces}">
                <p class="text-body-secondary">Aucune pièce déposée pour l'instant.</p>
            </c:when>
            <c:otherwise>
                <ul class="list-group mb-3">
                    <c:forEach var="piece" items="${pieces}">
                        <li class="list-group-item d-flex justify-content-between align-items-center gap-3">
                            <a href="${ctx}/fichiers/${piece.id}" target="_blank" rel="noopener"><c:out
                                    value="${piece.nomOriginal}"/></a>
                            <span class="small text-body-secondary text-nowrap">
                                ${piece.dateDepot.format(formatDate)} ·
                                <fmt:formatNumber value="${piece.taille / 1024}" maxFractionDigits="1"/> Ko
                            </span>
                        </li>
                    </c:forEach>
                </ul>
            </c:otherwise>
        </c:choose>

        <c:if test="${ajoutPossible}">
            <form method="post" enctype="multipart/form-data" class="card card-body mb-4"
                  action="${ctx}/client/sinistres/pieces?${_csrf.parameterName}=${_csrf.token}&amp;sinistreId=${sinistre.id}">
                <label for="fichiers" class="form-label">Ajouter des pièces</label>
                <input type="file" id="fichiers" name="fichiers" class="form-control" multiple
                       accept=".pdf,.jpg,.jpeg,.png">
                <div class="form-text">
                    PDF, JPG ou PNG, 5 Mo maximum par fichier. Encore ${piecesRestantes}
                    pièce${piecesRestantes > 1 ? 's' : ''} possible${piecesRestantes > 1 ? 's' : ''}.
                </div>
                <div class="mt-3">
                    <button type="submit" class="btn btn-primary">Envoyer</button>
                </div>
            </form>
        </c:if>

        <h2 class="h5">Suivi du dossier</h2>
        <ul class="list-unstyled mb-4">
            <c:forEach var="ligne" items="${historique}">
                <li class="mb-2">
                    <span class="small text-body-secondary">${ligne.dateChangement.format(formatDateHeure)}</span>
                    <br>
                    <c:set var="statut" value="${ligne.nouveauStatut}"/>
                    <%@ include file="/WEB-INF/views/common/_statut-sinistre.jsp" %>
                    <c:if test="${not empty ligne.commentaire}">
                        <span class="ms-1"><c:out value="${ligne.commentaire}"/></span>
                    </c:if>
                </li>
            </c:forEach>
        </ul>

        <h2 class="h5">Messages de votre conseiller</h2>
        <c:choose>
            <c:when test="${empty commentaires}">
                <p class="text-body-secondary">Aucun message pour l'instant.</p>
            </c:when>
            <c:otherwise>
                <c:forEach var="msg" items="${commentaires}">
                    <div class="card mb-2">
                        <div class="card-body py-2">
                            <p class="small text-body-secondary mb-1">
                                <c:out value="${msg.auteur.prenom} ${msg.auteur.nom}"/>,
                                le ${msg.dateCreation.format(formatDateHeure)}
                            </p>
                            <p class="mb-0" style="white-space: pre-line"><c:out value="${msg.contenu}"/></p>
                        </div>
                    </div>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
