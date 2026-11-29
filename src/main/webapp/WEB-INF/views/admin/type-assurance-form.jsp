<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Pas d'apostrophe dans une expression EL placée dans un attribut : Jasper retire le \' avant l'EL. --%>
<c:choose>
    <c:when test="${empty type}"><c:set var="titre" value="Nouveau type d'assurance"/></c:when>
    <c:otherwise><c:set var="titre" value="Modifier le type d'assurance"/></c:otherwise>
</c:choose>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Création et modification d'un type d'assurance (TypesAssuranceServlet).
    ${type} : le type modifié, absent en création (le code n'est alors pas modifiable) ;
    ${garanties} : les garanties actives à cocher ; ${cochees} : identifiants cochés ;
    ${valeurs.<champ>} et ${erreurs.<champ>} : saisie et erreurs.
--%>
<c:choose>
    <c:when test="${empty type}"><c:set var="action" value="/admin/types-assurance/nouveau"/></c:when>
    <c:otherwise><c:set var="action" value="/admin/types-assurance/${type.id}/modifier"/></c:otherwise>
</c:choose>
<div class="row justify-content-center">
    <div class="col-lg-7">
        <h1 class="h3 mb-4"><c:out value="${titre}"/></h1>

        <c:if test="${not empty erreurs.formulaire}">
            <div class="alert alert-danger" role="alert"><c:out value="${erreurs.formulaire}"/></div>
        </c:if>

        <form method="post" action="${ctx}${action}" novalidate>
            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>

            <div class="mb-3">
                <label for="code" class="form-label">Code</label>
                <input type="text" id="code" name="code" maxlength="30" required
                       class="form-control ${not empty erreurs.code ? 'is-invalid' : ''}"
                       value="${fn:escapeXml(valeurs.code)}" ${empty type ? '' : 'readonly'}>
                <c:if test="${not empty erreurs.code}">
                    <div class="invalid-feedback"><c:out value="${erreurs.code}"/></div>
                </c:if>
                <div class="form-text">
                    <c:choose>
                        <c:when test="${empty type}">Lettres majuscules et « _ », par exemple ASSURANCE_ANIMAUX.</c:when>
                        <c:otherwise>Le code ne peut pas être modifié.</c:otherwise>
                    </c:choose>
                </div>
            </div>

            <div class="mb-3">
                <label for="nom" class="form-label">Nom</label>
                <input type="text" id="nom" name="nom" maxlength="100" required
                       class="form-control ${not empty erreurs.nom ? 'is-invalid' : ''}"
                       value="${fn:escapeXml(valeurs.nom)}">
                <c:if test="${not empty erreurs.nom}">
                    <div class="invalid-feedback"><c:out value="${erreurs.nom}"/></div>
                </c:if>
            </div>

            <div class="mb-3">
                <label for="description" class="form-label">Description</label>
                <textarea id="description" name="description" rows="3"
                          class="form-control"><c:out value="${valeurs.description}"/></textarea>
            </div>

            <div class="mb-3">
                <label for="prixBase" class="form-label">Prix de base (€)</label>
                <input type="text" inputmode="decimal" id="prixBase" name="prixBase" required
                       class="form-control ${not empty erreurs.prixBase ? 'is-invalid' : ''}"
                       value="${fn:escapeXml(valeurs.prixBase)}">
                <c:if test="${not empty erreurs.prixBase}">
                    <div class="invalid-feedback"><c:out value="${erreurs.prixBase}"/></div>
                </c:if>
            </div>

            <fieldset class="mb-4">
                <legend class="form-label fs-6">Garanties proposées</legend>
                <c:forEach var="g" items="${garanties}">
                    <div class="form-check">
                        <input class="form-check-input ${not empty erreurs.garanties ? 'is-invalid' : ''}"
                               type="checkbox" name="garantieIds" id="garantie-${g.id}" value="${g.id}"
                               ${cochees.contains(g.id) ? 'checked' : ''}>
                        <label class="form-check-label" for="garantie-${g.id}">
                            <c:out value="${g.nom}"/> <code class="small"><c:out value="${g.code}"/></code>
                        </label>
                    </div>
                </c:forEach>
                <c:if test="${not empty erreurs.garanties}">
                    <div class="text-danger small mt-1"><c:out value="${erreurs.garanties}"/></div>
                </c:if>
            </fieldset>

            <div class="d-flex gap-3">
                <button type="submit" class="btn btn-primary">Enregistrer</button>
                <a class="btn btn-outline-secondary" href="${ctx}/admin/types-assurance">Annuler</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
