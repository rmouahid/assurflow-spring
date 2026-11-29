<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="titre" value="Connexion"/>
<%@ include file="/WEB-INF/views/common/_entete.jsp" %>
<%--
    Formulaire de connexion. La validation et la vérification des identifiants sont
    faites par ConnexionValidator et CompteService : la page affiche ${erreurs.<champ>}
    sous le champ, ${erreurs.formulaire} pour un identifiant faux, et réaffiche
    ${valeurs.email} (jamais le mot de passe).
--%>
<div class="row justify-content-center">
    <div class="col-md-8 col-lg-5">
        <h1 class="h3 mb-4">Connexion</h1>

        <c:if test="${not empty erreurs.formulaire}">
            <div class="alert alert-danger" role="alert"><c:out value="${erreurs.formulaire}"/></div>
        </c:if>

        <form method="post" action="${ctx}/connexion">
            <%@ include file="/WEB-INF/views/common/_csrf.jsp" %>

            <div class="mb-3">
                <label for="email" class="form-label">E-mail</label>
                <input type="email" id="email" name="email" maxlength="255" required autofocus autocomplete="email"
                       class="form-control ${not empty erreurs.email ? 'is-invalid' : ''}"
                       value="${fn:escapeXml(valeurs.email)}">
                <c:if test="${not empty erreurs.email}">
                    <div class="invalid-feedback"><c:out value="${erreurs.email}"/></div>
                </c:if>
            </div>
            <div class="mb-3">
                <label for="motDePasse" class="form-label">Mot de passe</label>
                <input type="password" id="motDePasse" name="motDePasse" required autocomplete="current-password"
                       class="form-control ${not empty erreurs.motDePasse ? 'is-invalid' : ''}">
                <c:if test="${not empty erreurs.motDePasse}">
                    <div class="invalid-feedback"><c:out value="${erreurs.motDePasse}"/></div>
                </c:if>
            </div>

            <div class="d-flex align-items-center gap-3">
                <button type="submit" class="btn btn-primary">Se connecter</button>
                <a href="${ctx}/inscription">Créer un compte</a>
            </div>
        </form>
    </div>
</div>
<%@ include file="/WEB-INF/views/common/_pied.jsp" %>
