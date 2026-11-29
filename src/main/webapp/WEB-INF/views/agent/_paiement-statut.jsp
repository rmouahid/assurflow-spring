<c:choose>
    <c:when test="${p.statut == 'PAYE'}">
        <span class="badge text-bg-success">Payé</span>
        <c:if test="${not empty p.datePaiement or not empty p.modePaiement}">
            <div class="text-body-secondary small">
                <c:if test="${not empty p.datePaiement}">
                    ${p.datePaiement.format(formatDate)}
                </c:if>
                <c:if test="${not empty p.datePaiement and not empty p.modePaiement}"> · </c:if>
                <c:out value="${p.modePaiement.libelle}"/>
            </div>
        </c:if>
    </c:when>
    <c:when test="${p.statut == 'ANNULE'}">
        <span class="badge text-bg-light border">Annulé</span>
    </c:when>
    <c:when test="${p.enRetard}">
        <span class="badge text-bg-danger">En retard</span>
    </c:when>
    <c:otherwise>
        <span class="badge text-bg-warning">En attente</span>
    </c:otherwise>
</c:choose>
