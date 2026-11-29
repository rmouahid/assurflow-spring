<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="${empty garantie ? 'Nouvelle garantie' : 'Modifier la garantie'}"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Création et modification d'une garantie (GarantiesServlet).
    ${garantie} : la garantie modifiée, absente en création (le code n'est alors pas modifiable) ;
    ${valeurs.<champ>} et ${erreurs.<champ>} : saisie et erreurs.
--%>
<c:choose>
    <c:when test="${empty garantie}"><c:set var="action" value="/agent/garanties/nouveau"/></c:when>
    <c:otherwise><c:set var="action" value="/agent/garanties/${garantie.id}/modifier"/></c:otherwise>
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
                       value="${fn:escapeXml(valeurs.code)}" ${empty garantie ? '' : 'readonly'}>
                <c:if test="${not empty erreurs.code}">
                    <div class="invalid-feedback"><c:out value="${erreurs.code}"/></div>
                </c:if>
                <div class="form-text">
                    <c:choose>
                        <c:when test="${empty garantie}">Lettres majuscules et « _ », par exemple BRIS_DE_GLACE.</c:when>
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

            <div class="row">
                <div class="col-md-4 mb-3">
                    <label for="plafond" class="form-label">Plafond (€)</label>
                    <input type="text" inputmode="decimal" id="plafond" name="plafond" required
                           class="form-control ${not empty erreurs.plafond ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.plafond)}">
                    <c:if test="${not empty erreurs.plafond}">
                        <div class="invalid-feedback"><c:out value="${erreurs.plafond}"/></div>
                    </c:if>
                </div>
                <div class="col-md-4 mb-3">
                    <label for="franchise" class="form-label">Franchise (€)</label>
                    <input type="text" inputmode="decimal" id="franchise" name="franchise" required
                           class="form-control ${not empty erreurs.franchise ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.franchise)}">
                    <c:if test="${not empty erreurs.franchise}">
                        <div class="invalid-feedback"><c:out value="${erreurs.franchise}"/></div>
                    </c:if>
                </div>
                <div class="col-md-4 mb-3">
                    <label for="tarifAnnuel" class="form-label">Tarif annuel (€)</label>
                    <input type="text" inputmode="decimal" id="tarifAnnuel" name="tarifAnnuel" required
                           class="form-control ${not empty erreurs.tarifAnnuel ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.tarifAnnuel)}">
                    <c:if test="${not empty erreurs.tarifAnnuel}">
                        <div class="invalid-feedback"><c:out value="${erreurs.tarifAnnuel}"/></div>
                    </c:if>
                </div>
            </div>

            <div class="d-flex gap-3">
                <button type="submit" class="btn btn-primary">Enregistrer</button>
                <a class="btn btn-outline-secondary" href="${ctx}/agent/garanties">Annuler</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
