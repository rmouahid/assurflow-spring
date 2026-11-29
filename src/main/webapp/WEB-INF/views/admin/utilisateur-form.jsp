<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="Nouveau compte"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Création d'un compte agent ou admin (UtilisateursServlet, /admin/utilisateurs/nouveau).
    ${erreurs.<champ>} sous chaque champ, ${valeurs.<champ>} réaffichées (jamais le mot de passe) ;
    ${roles} : AGENT et ADMIN seulement.
--%>
<div class="row justify-content-center">
    <div class="col-lg-8">
        <h1 class="h3 mb-4">Nouveau compte</h1>

        <form method="post" action="${ctx}/admin/utilisateurs/nouveau">
            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>

            <div class="row">
                <div class="col-md-6 mb-3">
                    <label for="prenom" class="form-label">Prénom</label>
                    <input type="text" id="prenom" name="prenom" maxlength="100" required
                           class="form-control ${not empty erreurs.prenom ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.prenom)}">
                    <c:if test="${not empty erreurs.prenom}">
                        <div class="invalid-feedback"><c:out value="${erreurs.prenom}"/></div>
                    </c:if>
                </div>
                <div class="col-md-6 mb-3">
                    <label for="nom" class="form-label">Nom</label>
                    <input type="text" id="nom" name="nom" maxlength="100" required
                           class="form-control ${not empty erreurs.nom ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.nom)}">
                    <c:if test="${not empty erreurs.nom}">
                        <div class="invalid-feedback"><c:out value="${erreurs.nom}"/></div>
                    </c:if>
                </div>
            </div>

            <div class="row">
                <div class="col-md-6 mb-3">
                    <label for="email" class="form-label">E-mail</label>
                    <input type="email" id="email" name="email" maxlength="255" required autocomplete="off"
                           class="form-control ${not empty erreurs.email ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.email)}">
                    <c:if test="${not empty erreurs.email}">
                        <div class="invalid-feedback"><c:out value="${erreurs.email}"/></div>
                    </c:if>
                </div>
                <div class="col-md-6 mb-3">
                    <label for="telephone" class="form-label">Téléphone <span class="text-body-secondary">(facultatif)</span></label>
                    <input type="tel" id="telephone" name="telephone" maxlength="20"
                           class="form-control ${not empty erreurs.telephone ? 'is-invalid' : ''}"
                           value="${fn:escapeXml(valeurs.telephone)}">
                    <c:if test="${not empty erreurs.telephone}">
                        <div class="invalid-feedback"><c:out value="${erreurs.telephone}"/></div>
                    </c:if>
                </div>
            </div>

            <div class="row">
                <div class="col-md-6 mb-3">
                    <label for="role" class="form-label">Rôle</label>
                    <select id="role" name="role" required
                            class="form-select ${not empty erreurs.role ? 'is-invalid' : ''}">
                        <option value="">Choisir…</option>
                        <c:forEach var="r" items="${roles}">
                            <option value="${r}" ${valeurs.role == r.name() ? 'selected' : ''}>
                                ${r == 'ADMIN' ? 'Administrateur' : 'Agent'}
                            </option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty erreurs.role}">
                        <div class="invalid-feedback"><c:out value="${erreurs.role}"/></div>
                    </c:if>
                </div>
                <div class="col-md-6 mb-3">
                    <label for="motDePasse" class="form-label">Mot de passe provisoire</label>
                    <input type="password" id="motDePasse" name="motDePasse" required autocomplete="new-password"
                           class="form-control ${not empty erreurs.motDePasse ? 'is-invalid' : ''}">
                    <c:choose>
                        <c:when test="${not empty erreurs.motDePasse}">
                            <div class="invalid-feedback"><c:out value="${erreurs.motDePasse}"/></div>
                        </c:when>
                        <c:otherwise>
                            <div class="form-text">Au moins 8 caractères, dont une lettre et un chiffre.</div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>

            <div class="d-flex align-items-center gap-3 mt-2">
                <button type="submit" class="btn btn-primary">Créer le compte</button>
                <a href="${ctx}/admin/utilisateurs">Annuler</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
