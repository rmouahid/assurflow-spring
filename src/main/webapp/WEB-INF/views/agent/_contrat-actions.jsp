<%--
    Zone « Actions » de la fiche contrat de l'agent (agent/contrat.jsp).
    N'affiche que les actions de ${actions} (ContratService.actionsPossibles) ; le service revérifie
    toujours les règles. Les actions qui exigent un motif (refuser, suspendre, résilier) ouvrent une
    fenêtre modale.
--%>
<c:set var="actionUrl" value="${ctx}/agent/contrats/${contrat.id}"/>
<c:if test="${actions.contains('renouveler')}">
    <form method="post" action="${actionUrl}/renouveler" class="mb-2">
        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
        <button type="submit" class="btn btn-primary w-100">Renouveler</button>
    </form>
</c:if>
<c:if test="${actions.contains('modifier')}">
    <a class="btn btn-outline-primary w-100 mb-2" href="${actionUrl}/modifier">
        ${contrat.statut == 'ACTIF' ? 'Modifier les garanties' : 'Modifier le contrat'}</a>
</c:if>
<c:if test="${actions.contains('activer')}">
    <form method="post" action="${actionUrl}/activer" class="mb-2">
        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
        <button type="submit" class="btn btn-success w-100">Valider la demande</button>
    </form>
</c:if>
<c:if test="${actions.contains('reactiver')}">
    <form method="post" action="${actionUrl}/reactiver" class="mb-2">
        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
        <button type="submit" class="btn btn-success w-100">Réactiver</button>
    </form>
</c:if>
<c:if test="${actions.contains('refuser')}">
    <button type="button" class="btn btn-outline-danger w-100 mb-2"
            data-bs-toggle="modal" data-bs-target="#modale-refuser">Refuser la demande</button>
    <div class="modal fade" id="modale-refuser" tabindex="-1" aria-labelledby="titre-refuser" aria-hidden="true">
        <div class="modal-dialog">
            <form method="post" action="${actionUrl}/refuser" class="modal-content">
                <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                <div class="modal-header">
                    <h2 class="modal-title h5" id="titre-refuser">Refuser la demande</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Fermer"></button>
                </div>
                <div class="modal-body">
                    <label for="motif-refuser" class="form-label">Motif du refus</label>
                    <textarea id="motif-refuser" name="motif" class="form-control" rows="3"
                              required maxlength="500"></textarea>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Annuler</button>
                    <button type="submit" class="btn btn-danger">Confirmer le refus</button>
                </div>
            </form>
        </div>
    </div>
</c:if>
<c:if test="${actions.contains('suspendre')}">
    <button type="button" class="btn btn-outline-secondary w-100 mb-2"
            data-bs-toggle="modal" data-bs-target="#modale-suspendre">Suspendre</button>
    <div class="modal fade" id="modale-suspendre" tabindex="-1" aria-labelledby="titre-suspendre" aria-hidden="true">
        <div class="modal-dialog">
            <form method="post" action="${actionUrl}/suspendre" class="modal-content">
                <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                <div class="modal-header">
                    <h2 class="modal-title h5" id="titre-suspendre">Suspendre le contrat</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Fermer"></button>
                </div>
                <div class="modal-body">
                    <label for="motif-suspendre" class="form-label">Motif de la suspension</label>
                    <textarea id="motif-suspendre" name="motif" class="form-control" rows="3"
                              required maxlength="500"></textarea>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Annuler</button>
                    <button type="submit" class="btn btn-secondary">Confirmer la suspension</button>
                </div>
            </form>
        </div>
    </div>
</c:if>
<c:if test="${actions.contains('resilier')}">
    <button type="button" class="btn btn-outline-danger w-100 mb-2"
            data-bs-toggle="modal" data-bs-target="#modale-resilier">Résilier</button>
    <div class="modal fade" id="modale-resilier" tabindex="-1" aria-labelledby="titre-resilier" aria-hidden="true">
        <div class="modal-dialog">
            <form method="post" action="${actionUrl}/resilier" class="modal-content">
                <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                <div class="modal-header">
                    <h2 class="modal-title h5" id="titre-resilier">Résilier le contrat</h2>
                    <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Fermer"></button>
                </div>
                <div class="modal-body">
                    <label for="motif-resilier" class="form-label">Motif de la résiliation</label>
                    <textarea id="motif-resilier" name="motif" class="form-control mb-2" rows="3"
                              required maxlength="500"></textarea>
                    <p class="small text-body-secondary mb-0">Les échéances non payées seront annulées.</p>
                </div>
                <div class="modal-footer">
                    <button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Annuler</button>
                    <button type="submit" class="btn btn-danger">Confirmer la résiliation</button>
                </div>
            </form>
        </div>
    </div>
</c:if>
<c:if test="${empty actions}">
    <p class="text-body-secondary mb-0">Aucune action possible : le contrat est terminé.</p>
</c:if>
