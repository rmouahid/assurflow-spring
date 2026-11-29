<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Mes paiements"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<fmt:setLocale value="fr_FR"/>

<h1 class="h3 mb-3">Mes paiements</h1>
<c:if test="${not empty contrat}">
    <p class="mb-4">
        Contrat <a href="${ctx}/client/contrats/${contrat.id}"><c:out value="${contrat.numero}"/></a>
        <span class="mx-2" aria-hidden="true">·</span>
        <a href="${ctx}/client/paiements">Voir tous mes paiements</a>
    </p>
</c:if>

<div class="row row-cols-1 row-cols-sm-2 row-cols-lg-4 g-3 mb-4">
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h6 text-body-secondary">Payé cette année</h2>
                <p class="fs-5 mb-0"><fmt:formatNumber value="${resume.totalPayeAnnee()}" type="currency"
                                                       currencyCode="EUR"/></p>
            </div>
        </div>
    </div>
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h6 text-body-secondary">Montant en attente</h2>
                <p class="fs-5 mb-0"><fmt:formatNumber value="${resume.montantEnAttente()}" type="currency"
                                                       currencyCode="EUR"/></p>
            </div>
        </div>
    </div>
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h6 text-body-secondary">Prochaine échéance</h2>
                <c:set var="prochaine" value="${resume.prochaineEcheance()}"/>
                <p class="fs-5 mb-0">${empty prochaine ? 'Aucune' : prochaine.format(formatDate)}</p>
            </div>
        </div>
    </div>
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h6 text-body-secondary">Échéances en retard</h2>
                <p class="fs-5 mb-0">${resume.nombreEnRetard()}</p>
            </div>
        </div>
    </div>
</div>

<c:set var="modes" value="${{'CARTE': 'Carte', 'VIREMENT': 'Virement', 'PRELEVEMENT': 'Prélèvement',
                            'CHEQUE': 'Chèque', 'ESPECES': 'Espèces'}}"/>
<c:forEach var="section" items="${[
        {'titre': 'Prochaines échéances', 'paiements': resume.prochainesEcheances(), 'vide': 'Aucune échéance à venir.'},
        {'titre': 'En retard', 'paiements': resume.enRetard(), 'vide': 'Aucune échéance en retard.'},
        {'titre': 'Payés', 'paiements': resume.payes(), 'vide': 'Aucun paiement effectué.'},
        {'titre': 'Historique complet', 'paiements': resume.historique(), 'vide': 'Aucun paiement à afficher.'}
    ]}">
    <section class="mb-4">
        <h2 class="h5"><c:out value="${section.titre}"/></h2>
        <c:choose>
            <c:when test="${empty section.paiements}">
                <p class="text-body-secondary"><c:out value="${section.vide}"/></p>
            </c:when>
            <c:otherwise>
                <div class="table-responsive">
                    <table class="table align-middle">
                        <caption class="visually-hidden"><c:out value="${section.titre}"/></caption>
                        <thead>
                        <tr>
                            <th scope="col">Référence</th>
                            <th scope="col">Contrat</th>
                            <th scope="col">Échéance</th>
                            <th scope="col" class="text-end">Montant</th>
                            <th scope="col">Statut</th>
                            <th scope="col">Date de paiement</th>
                            <th scope="col">Mode</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="p" items="${section.paiements}">
                            <tr>
                                <td><c:out value="${p.reference}"/></td>
                                <td><a href="${ctx}/client/contrats/${p.contrat.id}"><c:out value="${p.contrat.numero}"/></a></td>
                                <td class="text-nowrap">${p.dateEcheance.format(formatDate)}</td>
                                <td class="text-end text-nowrap"><fmt:formatNumber value="${p.montant}" type="currency"
                                                                                  currencyCode="EUR"/></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${p.statut == 'PAYE'}">
                                            <span class="badge text-bg-success">Payé</span>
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
                                </td>
                                <td class="text-nowrap">${empty p.datePaiement ? '—' : p.datePaiement.format(formatDate)}</td>
                                <td><c:out value="${empty p.modePaiement ? '—' : modes[p.modePaiement.name()]}"/></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</c:forEach>

<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
