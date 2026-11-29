<c:if test="${p.statut == 'EN_ATTENTE'}">
    <form method="post" action="${ctx}/agent/paiements/${p.id}/enregistrer"
          class="d-flex flex-wrap align-items-end gap-2">
        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
        <c:if test="${not empty contrat}">
            <input type="hidden" name="contratRetour" value="${contrat.id}">
        </c:if>
        <div>
            <label for="date-paiement-${p.id}" class="form-label small mb-1">Date de paiement</label>
            <input type="date" id="date-paiement-${p.id}" name="datePaiement" class="form-control form-control-sm"
                   value="${aujourdhui}" max="${aujourdhui}" required>
        </div>
        <div>
            <label for="mode-paiement-${p.id}" class="form-label small mb-1">Mode</label>
            <select id="mode-paiement-${p.id}" name="modePaiement" class="form-select form-select-sm" required>
                <option value="">Choisir</option>
                <c:forEach var="mode" items="${modesPaiement}">
                    <option value="${mode.name()}"><c:out value="${mode.libelle}"/></option>
                </c:forEach>
            </select>
        </div>
        <button type="submit" class="btn btn-primary btn-sm">Enregistrer</button>
    </form>
</c:if>
