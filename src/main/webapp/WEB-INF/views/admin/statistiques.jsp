<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="titre" value="Statistiques globales"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
Statistiques globales de l'administrateur (AdminStatistiqueController).
${admin} : TableauAdmin de la période affichée ; ${tableau} : son activité, lue par le fragment
_graphiques-activite.jsp ; ${taux} : taux de performance, libellé → valeur (null = « — ») ;
${valeurs.du|au} : dates saisies ; ${erreur} : période refusée ; ${donneesJson} : données des graphiques,
déjà en JSON échappé par le contrôleur ; ${formatDate} : format des dates.
--%>
<fmt:setLocale value="fr_FR"/>
<div class="d-flex flex-wrap justify-content-between align-items-end gap-3 mb-4">
    <div>
        <h1 class="h3 mb-1">Statistiques globales</h1>
        <p class="text-body-secondary mb-0">
            Du ${tableau.du.format(formatDate)} au ${tableau.au.format(formatDate)}
        </p>
    </div>
    <form method="get" action="${ctx}/admin/statistiques" class="d-flex flex-wrap align-items-end gap-2">
        <div>
            <label for="du" class="form-label small mb-1">Du</label>
            <input type="date" id="du" name="du" class="form-control" value="${fn:escapeXml(valeurs.du)}">
        </div>
        <div>
            <label for="au" class="form-label small mb-1">Au</label>
            <input type="date" id="au" name="au" class="form-control" value="${fn:escapeXml(valeurs.au)}">
        </div>
        <button type="submit" class="btn btn-primary">Afficher</button>
        <a class="btn btn-outline-secondary" href="${ctx}/admin/statistiques">12 derniers mois</a>
    </form>
</div>

<c:if test="${not empty erreur}">
    <div class="alert alert-warning" role="alert">
        <c:out value="${erreur}"/> Ce sont les 12 derniers mois qui sont affichés.
    </div>
</c:if>

<h2 class="h5 mb-3">Activité</h2>
<%@ include file="/WEB-INF/views/common/_graphiques-activite.jsp" %>

<h2 class="h5 mt-5 mb-3">Finances</h2>
<div class="row g-3 mb-4">
    <div class="col-md-4">
        <div class="card h-100">
            <div class="card-body">
                <p class="text-body-secondary small mb-1">Chiffre d'affaires sur la période</p>
                <p class="h3 mb-0"><fmt:formatNumber value="${admin.chiffreAffaires}" minFractionDigits="2"
                        maxFractionDigits="2"/> €</p>
            </div>
        </div>
    </div>
    <div class="col-md-4">
        <div class="card h-100">
            <div class="card-body">
                <p class="text-body-secondary small mb-1">Primes annuelles des contrats actifs, à ce jour</p>
                <p class="h3 mb-0"><fmt:formatNumber value="${admin.primesContratsActifs}" minFractionDigits="2"
                        maxFractionDigits="2"/> €</p>
            </div>
        </div>
    </div>
    <div class="col-md-4">
        <div class="card h-100">
            <div class="card-body">
                <p class="text-body-secondary small mb-1">Indemnisations versées sur la période</p>
                <p class="h3 mb-0"><fmt:formatNumber value="${admin.indemnisationsVersees}" minFractionDigits="2"
                        maxFractionDigits="2"/> €</p>
            </div>
        </div>
    </div>
    <div class="col-12">
        <div class="card">
            <div class="card-body">
                <h3 class="h6 card-title">Revenus encaissés par mois</h3>
                <canvas id="graphique-revenus" role="img" aria-label="Revenus encaissés par mois" height="90"></canvas>
            </div>
        </div>
    </div>
</div>

<h2 class="h5 mb-3">Performance</h2>
<div class="row row-cols-2 row-cols-lg-5 g-3 mb-4">
    <c:forEach var="t" items="${taux}">
        <div class="col">
            <div class="card h-100">
                <div class="card-body">
                    <p class="text-body-secondary small mb-1"><c:out value="${t.key}"/></p>
                    <p class="h3 mb-0">
                        <c:choose>
                            <c:when test="${empty t.value}">—</c:when>
                            <c:otherwise><fmt:formatNumber value="${t.value}" type="percent" minFractionDigits="1"
                                    maxFractionDigits="1"/></c:otherwise>
                        </c:choose>
                    </p>
                </div>
            </div>
        </div>
    </c:forEach>
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <p class="text-body-secondary small mb-1">Délai moyen de traitement</p>
                <p class="h3 mb-0">
                    <c:choose>
                        <c:when test="${empty admin.delaiMoyenTraitementJours}">—</c:when>
                        <c:otherwise><fmt:formatNumber value="${admin.delaiMoyenTraitementJours}"
                                maxFractionDigits="1"/> j</c:otherwise>
                    </c:choose>
                </p>
            </div>
        </div>
    </div>
</div>
<p class="small text-body-secondary mb-4">
    Sinistralité : indemnisations versées / primes encaissées sur la période (peut dépasser 100 %).
    Échéances en retard : à ce jour, quelle que soit la période.
</p>

<div class="card mb-4">
    <div class="card-body">
        <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
            <div>
                <h2 class="h5 card-title mb-1">Synthèse IA</h2>
                <p class="small text-body-secondary mb-0">
                    Seuls les indicateurs agrégés de la période affichée sont envoyés au modèle :
                    aucun nom, e-mail ni numéro de client ou de contrat.
                </p>
            </div>
            <c:choose>
                <c:when test="${iaConfiguree}">
                    <form method="post" action="${ctx}/admin/statistiques/analyse" id="form-analyse">
                        <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>
                        <input type="hidden" name="du" value="${admin.activite.du}">
                        <input type="hidden" name="au" value="${admin.activite.au}">
                        <button type="submit" class="btn btn-primary">Analyser</button>
                    </form>
                </c:when>
                <c:otherwise>
                    <button type="button" class="btn btn-outline-secondary" disabled>L'assistant n'est pas configuré.</button>
                </c:otherwise>
            </c:choose>
        </div>
        <div id="synthese-ia">
            <c:if test="${not empty synthese}">
                <p class="small text-body-secondary mb-1">
                    Période du ${synthese.du.format(formatDate)} au ${synthese.au.format(formatDate)}
                </p>
                <div class="message-ia-texte"><c:out value="${synthese.texte}"/></div>
            </c:if>
        </div>
        <script>
            // l'appel au modèle prend quelques secondes : un seul envoi
            (function () {
                var form = document.getElementById('form-analyse');
                if (form) {
                    form.addEventListener('submit', function () {
                        var bouton = form.querySelector('button');
                        bouton.disabled = true;
                        bouton.textContent = 'Analyse en cours…';
                    });
                }
            })();
        </script>
    </div>
</div>

<script>
// Courbe des revenus : même JSON que les graphiques d'activité, Chart.js est chargé par le fragment.
(function () {
    if (typeof Chart === 'undefined') {
        return;
    }
    var revenus = JSON.parse(document.getElementById('donnees').textContent).revenusParMois;
    new Chart(document.getElementById('graphique-revenus'), {
        type: 'line',
        data: { labels: revenus.labels, datasets: [{ label: 'Revenus (€)', data: revenus.valeurs }] },
        options: { scales: { y: { beginAtZero: true } }, plugins: { legend: { display: false } } }
    });
})();
</script>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
