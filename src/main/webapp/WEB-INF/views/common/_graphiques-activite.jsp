<%--
Graphiques d'activité, communs à la page de l'agent et à celle de l'administrateur : les chiffres clés en
HTML (lisibles sans JavaScript), puis les cinq graphiques Chart.js. Attend ${tableau} (TableauAgent) et
${donneesJson} (JSON posé par le contrôleur, déjà échappé). Le fragment charge Chart.js : une page qui ajoute
ses propres graphiques les crée après l'inclusion.
--%>
<div class="row row-cols-2 row-cols-lg-4 g-3 mb-4">
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <p class="text-body-secondary small mb-1">Clients, à ce jour</p>
                <p class="h3 mb-0">${tableau.clientsTotal}</p>
            </div>
        </div>
    </div>
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <p class="text-body-secondary small mb-1">Nouveaux clients sur la période</p>
                <p class="h3 mb-0">${tableau.nouveauxClients}</p>
            </div>
        </div>
    </div>
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <p class="text-body-secondary small mb-1">Contrats actifs, à ce jour</p>
                <p class="h3 mb-0">${tableau.contratsActifs}</p>
            </div>
        </div>
    </div>
    <div class="col">
        <div class="card h-100">
            <div class="card-body">
                <p class="text-body-secondary small mb-1">Sinistres en cours</p>
                <p class="h3 mb-0">${tableau.sinistresEnCours}</p>
                <p class="small text-body-secondary mb-0">déclarés sur la période, pas encore décidés</p>
            </div>
        </div>
    </div>
</div>

<div class="row g-4">
    <div class="col-lg-4">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h6 card-title">Contrats par statut
                    <span class="fw-normal text-body-secondary">(aujourd'hui)</span></h2>
                <canvas id="graphique-contrats-statut" role="img" aria-label="Contrats par statut"></canvas>
            </div>
        </div>
    </div>
    <div class="col-lg-8">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h6 card-title">Contrats créés par mois</h2>
                <canvas id="graphique-contrats-mois" role="img" aria-label="Contrats créés par mois"></canvas>
            </div>
        </div>
    </div>
    <div class="col-lg-6">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h6 card-title">Sinistres déclarés, par statut</h2>
                <canvas id="graphique-sinistres-statut" role="img" aria-label="Sinistres par statut"></canvas>
            </div>
        </div>
    </div>
    <div class="col-lg-6">
        <div class="card h-100">
            <div class="card-body">
                <h2 class="h6 card-title">Sinistres déclarés, par type</h2>
                <canvas id="graphique-sinistres-type" role="img" aria-label="Sinistres par type"></canvas>
            </div>
        </div>
    </div>
    <div class="col-12">
        <div class="card">
            <div class="card-body">
                <h2 class="h6 card-title">Clients par type d'assurance
                    <span class="fw-normal text-body-secondary">(au moins un contrat actif, aujourd'hui)</span></h2>
                <canvas id="graphique-clients-type" role="img" aria-label="Clients par type d'assurance"
                        height="90"></canvas>
            </div>
        </div>
    </div>
</div>

<script type="application/json" id="donnees">${donneesJson}</script>
<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.6/dist/chart.umd.min.js"></script>
<script>
// Les données viennent du JSON posé par le contrôleur ; rien n'est écrit ici par la JSP.
(function () {
    if (typeof Chart === 'undefined') {
        return; // CDN injoignable : les chiffres clés restent affichés au-dessus
    }
    var donnees = JSON.parse(document.getElementById('donnees').textContent);

    function graphique(id, type, serie, options) {
        var echelles = {
            x: { beginAtZero: true, ticks: { precision: 0 } },
            y: { beginAtZero: true, ticks: { precision: 0 } }
        };
        new Chart(document.getElementById(id), {
            type: type,
            data: {
                labels: serie.labels,
                datasets: [{ label: options.titre, data: serie.valeurs }]
            },
            options: {
                indexAxis: options.horizontal ? 'y' : 'x',
                scales: type === 'doughnut' ? {} : echelles,
                plugins: { legend: { display: type === 'doughnut', position: 'bottom' } }
            }
        });
    }

    graphique('graphique-contrats-statut', 'doughnut', donnees.contratsParStatut, { titre: 'Contrats' });
    graphique('graphique-contrats-mois', 'line', donnees.contratsParMois, { titre: 'Contrats créés' });
    graphique('graphique-sinistres-statut', 'bar', donnees.sinistresParStatut, { titre: 'Sinistres' });
    graphique('graphique-sinistres-type', 'bar', donnees.sinistresParType, { titre: 'Sinistres', horizontal: true });
    graphique('graphique-clients-type', 'bar', donnees.clientsParType, { titre: 'Clients' });
})();
</script>
