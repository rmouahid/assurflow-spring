<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="Déclarer un sinistre"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Déclaration d'un sinistre (SinistresClientServlet).
    ${contrats} : contrats actifs du client ; ${contratChoisi} : contrat choisi, avec ses garanties, ou vide ;
    ${garanties} : garanties du contrat choisi ; ${types} : types de sinistre ; ${typeChoisi} : type choisi ;
    ${piecesRequises} : documents à fournir pour ce type ; ${valeurs.<champ>} et ${erreurs.<champ>} : saisie
    et erreurs ; ${aujourdhui} : date du jour (yyyy-MM-dd).
    Changer de contrat ou de type renvoie le formulaire en GET (bouton « Actualiser ») pour recharger
    les garanties et les documents à fournir sans perdre la saisie.
--%>
<div class="row justify-content-center">
    <div class="col-lg-8">
        <h1 class="h3 mb-4">Déclarer un sinistre</h1>

        <c:choose>
            <c:when test="${empty contrats}">
                <div class="alert alert-info" role="status">Vous n'avez pas de contrat actif.</div>
                <a href="${ctx}/client/contrats" class="btn btn-outline-primary">Voir mes contrats</a>
            </c:when>
            <c:otherwise>
                <c:if test="${not empty erreurs.formulaire}">
                    <div class="alert alert-danger" role="alert"><c:out value="${erreurs.formulaire}"/></div>
                </c:if>

                <form method="post" action="${ctx}/client/sinistres/nouveau" id="form-sinistre" novalidate>
                    <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>

                    <div class="row">
                        <div class="col-md-6 mb-3">
                            <label for="contrat" class="form-label">Contrat concerné</label>
                            <select id="contrat" name="contrat" data-actualiser
                                    class="form-select ${not empty erreurs.contrat ? 'is-invalid' : ''}">
                                <option value="">Choisir…</option>
                                <c:forEach var="ct" items="${contrats}">
                                    <option value="${ct.id}" ${valeurs.contrat == ct.id.toString() ? 'selected' : ''}>
                                        <c:out value="${ct.numero} — ${ct.typeAssurance.nom}"/></option>
                                </c:forEach>
                            </select>
                            <c:if test="${not empty erreurs.contrat}">
                                <div class="invalid-feedback"><c:out value="${erreurs.contrat}"/></div>
                            </c:if>
                        </div>
                        <div class="col-md-6 mb-3">
                            <label for="garantie" class="form-label">Garantie concernée</label>
                            <select id="garantie" name="garantie" ${empty contratChoisi ? 'disabled' : ''}
                                    class="form-select ${not empty erreurs.garantie ? 'is-invalid' : ''}">
                                <option value="">${empty contratChoisi ? 'Choisissez d\'abord un contrat' : 'Choisir…'}</option>
                                <c:forEach var="g" items="${garanties}">
                                    <option value="${g.id}" ${valeurs.garantie == g.id.toString() ? 'selected' : ''}>
                                        <c:out value="${g.nom}"/></option>
                                </c:forEach>
                            </select>
                            <c:if test="${not empty erreurs.garantie}">
                                <div class="invalid-feedback"><c:out value="${erreurs.garantie}"/></div>
                            </c:if>
                        </div>
                    </div>

                    <div class="row">
                        <div class="col-md-6 mb-3">
                            <label for="type" class="form-label">Type de sinistre</label>
                            <select id="type" name="type" data-actualiser
                                    class="form-select ${not empty erreurs.typeSinistre ? 'is-invalid' : ''}">
                                <option value="">Choisir…</option>
                                <c:forEach var="t" items="${types}">
                                    <option value="${t}" ${typeChoisi == t ? 'selected' : ''}>
                                        <c:out value="${t.libelle}"/></option>
                                </c:forEach>
                            </select>
                            <c:if test="${not empty erreurs.typeSinistre}">
                                <div class="invalid-feedback"><c:out value="${erreurs.typeSinistre}"/></div>
                            </c:if>
                        </div>
                        <div class="col-md-6 mb-3">
                            <label for="dateSurvenance" class="form-label">Date du sinistre</label>
                            <input type="date" id="dateSurvenance" name="dateSurvenance" max="${aujourdhui}"
                                   <c:if test="${not empty contratChoisi}">min="${contratChoisi.dateDebut}"</c:if>
                                   class="form-control ${not empty erreurs.dateSurvenance ? 'is-invalid' : ''}"
                                   value="${fn:escapeXml(valeurs.dateSurvenance)}">
                            <c:if test="${not empty erreurs.dateSurvenance}">
                                <div class="invalid-feedback"><c:out value="${erreurs.dateSurvenance}"/></div>
                            </c:if>
                        </div>
                    </div>

                    <div class="mb-3">
                        <label for="montantEstime" class="form-label">Montant estimé des dégâts (€)</label>
                        <input type="text" inputmode="decimal" id="montantEstime" name="montantEstime"
                               placeholder="1250,00"
                               class="form-control ${not empty erreurs.montantEstime ? 'is-invalid' : ''}"
                               value="${fn:escapeXml(valeurs.montantEstime)}">
                        <c:if test="${not empty erreurs.montantEstime}">
                            <div class="invalid-feedback"><c:out value="${erreurs.montantEstime}"/></div>
                        </c:if>
                    </div>

                    <div class="mb-3">
                        <label for="description" class="form-label">Description</label>
                        <textarea id="description" name="description" rows="5" maxlength="2000"
                                  class="form-control ${not empty erreurs.description ? 'is-invalid' : ''}"
                        ><c:out value="${valeurs.description}"/></textarea>
                        <c:if test="${not empty erreurs.description}">
                            <div class="invalid-feedback"><c:out value="${erreurs.description}"/></div>
                        </c:if>
                        <div class="form-text">Circonstances, lieu, dégâts constatés (20 caractères au moins).</div>
                    </div>

                    <div class="card mb-4">
                        <div class="card-body">
                            <h2 class="h6 card-title">Documents à fournir</h2>
                            <c:choose>
                                <c:when test="${empty typeChoisi}">
                                    <p class="mb-0 text-body-secondary">Choisissez le type de sinistre pour voir la liste.</p>
                                </c:when>
                                <c:when test="${empty piecesRequises}">
                                    <p class="mb-0 text-body-secondary">Aucun document particulier n'est demandé.</p>
                                </c:when>
                                <c:otherwise>
                                    <ul class="mb-0" id="pieces-requises">
                                        <c:forEach var="p" items="${piecesRequises}">
                                            <li><c:out value="${p.libelle}"/></li>
                                        </c:forEach>
                                    </ul>
                                </c:otherwise>
                            </c:choose>
                            <p class="small text-body-secondary mt-2 mb-0">
                                Vous les ajouterez juste après la déclaration (PDF, JPG ou PNG).</p>
                        </div>
                    </div>

                    <div class="d-flex gap-3">
                        <button type="submit" class="btn btn-primary">Déclarer le sinistre</button>
                        <button type="submit" id="actualiser" class="btn btn-outline-secondary"
                                formmethod="get" formaction="${ctx}/client/sinistres/nouveau">Actualiser</button>
                    </div>
                </form>
                <script>
                    // Changer de contrat ou de type recharge la page en GET, sans le jeton CSRF dans l'adresse.
                    (function () {
                        var form = document.getElementById('form-sinistre');
                        var actualiser = function (e) {
                            if (e) { e.preventDefault(); }
                            var params = new URLSearchParams(new FormData(form));
                            params.delete('${_csrf.parameterName}');
                            window.location = form.action + '?' + params.toString();
                        };
                        document.getElementById('actualiser').addEventListener('click', actualiser);
                        form.querySelectorAll('[data-actualiser]').forEach(function (champ) {
                            champ.addEventListener('change', function () { actualiser(); });
                        });
                    })();
                </script>
            </c:otherwise>
        </c:choose>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
